"""Signed drop-folder pipeline, CSV/XML adapters, JSON directory sync, rejection logs, and daily summary."""
from datetime import datetime, timezone
import csv
import hashlib
import hmac
import io
import json
import os
from pathlib import Path
import re
import shutil
import time
from xml.etree import ElementTree as ET

import httpx

from .database import connect, begin_order_write
from .security import password_hash

ALLOWED_CATEGORIES = {"Meals", "Snacks", "Drinks", "Desserts"}
STUDENT_ID_PATTERN = re.compile(r"^[0-9]{4}-[0-9]{4,5}$")
ALLOWED_ROLES = {"student", "staff", "admin"}


def get_hmac_secret() -> bytes:
    secret = os.getenv("CANTEENGO_HMAC_SECRET", "dev-integration-secret-key")
    return secret.encode("utf-8")


def compute_sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def sign_manifest(manifest_id: str, source_file: str, source_type: str, file_hash: str, timestamp: int) -> str:
    payload = f"{manifest_id}|{source_file}|{source_type}|{file_hash}|{timestamp}".encode("utf-8")
    return hmac.new(get_hmac_secret(), payload, hashlib.sha256).hexdigest()


def verify_manifest(manifest: dict, raw_bytes: bytes) -> tuple[bool, str]:
    required = {"manifest_id", "source_file", "source_type", "file_hash", "timestamp", "signature"}
    if not required.issubset(manifest.keys()):
        return False, "Missing required manifest fields"
    if manifest["source_type"] not in ("csv_inventory", "xml_catalog"):
        return False, f"Unsupported source_type: {manifest['source_type']}"
    actual_hash = compute_sha256(raw_bytes)
    if not hmac.compare_digest(actual_hash, str(manifest["file_hash"])):
        return False, "File SHA-256 hash mismatch (tampered payload)"
    expected_sig = sign_manifest(
        str(manifest["manifest_id"]),
        str(manifest["source_file"]),
        str(manifest["source_type"]),
        actual_hash,
        int(manifest["timestamp"]),
    )
    if not hmac.compare_digest(expected_sig, str(manifest["signature"])):
        return False, "Invalid HMAC signature"
    return True, "OK"


def _log_rejection(db, manifest_id: str, source_file: str, row_num: int, raw_record: str, reason: str, now: int):
    db.execute(
        "INSERT INTO rejection_logs(manifest_id,source_file,row_number,raw_record,reason,created_at) "
        "VALUES (?,?,?,?,?,?)",
        (manifest_id, source_file, row_num, raw_record[:500], reason, now),
    )


def process_signed_import(db_path: str, manifest: dict, raw_bytes: bytes, actor_id: int | None = None) -> dict:
    """Verify HMAC manifest, prevent replay, map CSV/XML into foods, and log rejections."""
    now = int(time.time())
    manifest_id = str(manifest.get("manifest_id", "UNKNOWN"))
    source_file = str(manifest.get("source_file", "unknown"))
    source_type = str(manifest.get("source_type", "unknown"))

    valid, reason = verify_manifest(manifest, raw_bytes)
    if not valid:
        with connect(db_path) as db:
            _log_rejection(db, manifest_id, source_file, 0, json.dumps(manifest), reason, now)
            db.execute(
                "INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
                "VALUES (?,?,?,'REJECTED_SECURITY',0,1,?)",
                (manifest_id, source_file, source_type, now),
            )
        return {"status": "REJECTED_SECURITY", "reason": reason, "accepted": 0, "rejected": 1}

    file_hash = compute_sha256(raw_bytes)
    accepted = 0
    rejected = 0

    with connect(db_path) as db:
        begin_order_write(db)
        existing = db.execute("SELECT 1 FROM used_manifests WHERE manifest_id=?", (manifest_id,)).fetchone()
        if existing:
            reason = "Replay detected: manifest_id already processed"
            _log_rejection(db, manifest_id, source_file, 0, manifest_id, reason, now)
            db.execute(
                "INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
                "VALUES (?,?,?,'REJECTED_REPLAY',0,1,?)",
                (manifest_id, source_file, source_type, now),
            )
            return {"status": "REJECTED_REPLAY", "reason": reason, "accepted": 0, "rejected": 1}

        db.execute(
            "INSERT INTO used_manifests(manifest_id,file_hash,processed_at) VALUES (?,?,?)",
            (manifest_id, file_hash, now),
        )

        if source_type == "csv_inventory":
            text = raw_bytes.decode("utf-8-sig")
            reader = csv.DictReader(io.StringIO(text))
            for idx, row in enumerate(reader, start=2):
                food_id = (row.get("item_code") or "").strip()
                qty_raw = (row.get("restock_qty") or "").strip()
                raw_str = json.dumps(row)
                if not food_id or not qty_raw.isdigit() or int(qty_raw) <= 0:
                    rejected += 1
                    _log_rejection(db, manifest_id, source_file, idx, raw_str, "Invalid item_code or restock_qty", now)
                    continue
                updated = db.execute("UPDATE foods SET stock=stock+? WHERE id=?", (int(qty_raw), food_id)).rowcount
                if updated != 1:
                    rejected += 1
                    _log_rejection(db, manifest_id, source_file, idx, raw_str, f"Unknown item_code: {food_id}", now)
                    continue
                accepted += 1

        elif source_type == "xml_catalog":
            try:
                root = ET.fromstring(raw_bytes.decode("utf-8"))
            except ET.ParseError as exc:
                rejected += 1
                _log_rejection(db, manifest_id, source_file, 1, raw_bytes.decode("utf-8", errors="replace"), f"XML parse error: {exc}", now)
                root = None

            if root is not None:
                for idx, elem in enumerate(root.findall("item"), start=1):
                    food_id = (elem.get("id") or "").strip()
                    name = (elem.get("name") or "").strip()
                    desc = (elem.get("description") or "Imported menu item").strip()
                    category = (elem.get("category") or "").strip()
                    emoji = (elem.get("emoji") or "🍽️").strip()
                    raw_str = ET.tostring(elem, encoding="unicode")
                    try:
                        price_centavos = int(round(float(elem.get("price_pesos", "0")) * 100))
                        stock = int(elem.get("stock", "-1"))
                    except ValueError:
                        price_centavos, stock = 0, -1

                    if not food_id or not name or category not in ALLOWED_CATEGORIES or price_centavos <= 0 or stock < 0:
                        rejected += 1
                        _log_rejection(db, manifest_id, source_file, idx, raw_str, "Invalid XML item fields or category", now)
                        continue

                    exists = db.execute("SELECT 1 FROM foods WHERE id=?", (food_id,)).fetchone()
                    if exists:
                        db.execute(
                            "UPDATE foods SET name=?,description=?,category=?,price_centavos=?,emoji=?,stock=? WHERE id=?",
                            (name, desc, category, price_centavos, emoji, stock, food_id),
                        )
                    else:
                        db.execute(
                            "INSERT INTO foods(id,name,description,category,price_centavos,emoji,stock) VALUES (?,?,?,?,?,?,?)",
                            (food_id, name, desc, category, price_centavos, emoji, stock),
                        )
                    accepted += 1

        status = "SUCCESS" if rejected == 0 else ("PARTIAL" if accepted > 0 else "FAILED_VALIDATION")
        db.execute(
            "INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
            "VALUES (?,?,?,?,?,?,?)",
            (manifest_id, source_file, source_type, status, accepted, rejected, now),
        )
        if actor_id is not None:
            db.execute(
                "INSERT INTO audit(actor,action,target,created_at) VALUES (?,?,?,?)",
                (actor_id, "DATA_IMPORT_" + status, f"{manifest_id}:{source_file}", now),
            )

    return {"status": status, "manifest_id": manifest_id, "accepted": accepted, "rejected": rejected}


def sync_student_directory_api(
    db_path: str,
    api_url: str,
    actor_id: int | None = None,
    transport: httpx.BaseTransport | None = None,
) -> dict:
    """Consume independent Student Directory JSON API with error handling & allow-list validation (R5, R10)."""
    now = int(time.time())
    manifest_id = f"API-STUDENTS-{now}"
    source_file = api_url

    try:
        with httpx.Client(timeout=8.0, follow_redirects=False, transport=transport) as client:
            resp = client.get(api_url)
            resp.raise_for_status()
            payload = resp.json()
    except (httpx.HTTPError, ValueError) as exc:
        reason = f"Student Directory API request failed: {exc}"
        with connect(db_path) as db:
            _log_rejection(db, manifest_id, source_file, 0, api_url, reason, now)
            db.execute(
                "INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
                "VALUES (?,?,'json_api','FAILED_UPSTREAM',0,1,?)",
                (manifest_id, source_file, now),
            )
        return {"status": "FAILED_UPSTREAM", "reason": reason, "accepted": 0, "rejected": 1}

    records = payload.get("students") if isinstance(payload, dict) else payload
    if not isinstance(records, list):
        reason = "Invalid JSON structure: expected a list or {'students': [...]}"
        with connect(db_path) as db:
            _log_rejection(db, manifest_id, source_file, 0, json.dumps(payload)[:500], reason, now)
            db.execute(
                "INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
                "VALUES (?,?,'json_api','FAILED_VALIDATION',0,1,?)",
                (manifest_id, source_file, now),
            )
        return {"status": "FAILED_VALIDATION", "reason": reason, "accepted": 0, "rejected": 1}

    accepted = 0
    rejected = 0
    default_pw_hash = password_hash(os.getenv("CANTEENGO_SYNC_DEFAULT_PASSWORD", "CanteenGo2026!"))

    with connect(db_path) as db:
        for idx, item in enumerate(records, start=1):
            raw_str = json.dumps(item)
            if not isinstance(item, dict):
                rejected += 1
                _log_rejection(db, manifest_id, source_file, idx, raw_str, "Record is not a JSON object", now)
                continue

            username = str(item.get("student_id") or "").strip()
            raw_role = str(item.get("role") or "student").strip().lower()
            role = "student" if raw_role == "undergraduate" else raw_role
            status_flag = str(item.get("status") or "active").strip().lower()

            if not STUDENT_ID_PATTERN.match(username):
                rejected += 1
                _log_rejection(db, manifest_id, source_file, idx, raw_str, f"Invalid student_id format: {username}", now)
                continue
            if role not in ALLOWED_ROLES:
                rejected += 1
                _log_rejection(db, manifest_id, source_file, idx, raw_str, f"Disallowed role: {raw_role}", now)
                continue
            if status_flag != "active":
                rejected += 1
                _log_rejection(db, manifest_id, source_file, idx, raw_str, f"Inactive student status: {status_flag}", now)
                continue

            exists = db.execute("SELECT 1 FROM users WHERE username=?", (username,)).fetchone()
            if not exists:
                db.execute(
                    "INSERT INTO users(username,password_hash,role) VALUES (?,?,?)",
                    (username, default_pw_hash, role),
                )
            accepted += 1

        status = "SUCCESS" if rejected == 0 else ("PARTIAL" if accepted > 0 else "FAILED_VALIDATION")
        db.execute(
            "INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
            "VALUES (?,?,'json_api',?,?,?,?)",
            (manifest_id, source_file, status, accepted, rejected, now),
        )
        if actor_id is not None:
            db.execute(
                "INSERT INTO audit(actor,action,target,created_at) VALUES (?,?,?,?)",
                (actor_id, "STUDENT_API_SYNC_" + status, manifest_id, now),
            )

    return {"status": status, "manifest_id": manifest_id, "accepted": accepted, "rejected": rejected}


def run_drop_folder_pipeline(db_path: str, drop_dir: Path) -> list[dict]:
    """Scan drop_dir for *.manifest.json, process paired data files, and archive them."""
    drop_dir.mkdir(parents=True, exist_ok=True)
    archive_dir = drop_dir / "archive"
    archive_dir.mkdir(exist_ok=True)
    results = []
    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")

    for manifest_file in sorted(drop_dir.glob("*.manifest.json")):
        try:
            manifest = json.loads(manifest_file.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            continue
        data_file = drop_dir / str(manifest.get("source_file", ""))
        if not data_file.is_file():
            continue
        raw_bytes = data_file.read_bytes()
        outcome = process_signed_import(db_path, manifest, raw_bytes)
        archived_data = archive_dir / f"{stamp}_{data_file.name}"
        archived_manifest = archive_dir / f"{stamp}_{manifest_file.name}"
        shutil.move(str(data_file), str(archived_data))
        shutil.move(str(manifest_file), str(archived_manifest))
        with connect(db_path) as db:
            db.execute(
                "UPDATE import_logs SET archive_path=? WHERE manifest_id=?",
                (str(archived_data), str(manifest.get("manifest_id", ""))),
            )
        outcome["archived_to"] = str(archived_data)
        results.append(outcome)
    return results


def generate_daily_summary(db_path: str) -> dict:
    """Produce daily import exception and low-stock summary (R2)."""
    since = int(time.time()) - 86400
    with connect(db_path) as db:
        imports = [dict(r) for r in db.execute(
            "SELECT manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at "
            "FROM import_logs WHERE created_at>=? ORDER BY id DESC", (since,)
        ).fetchall()]
        rejections = [dict(r) for r in db.execute(
            "SELECT manifest_id,source_file,row_number,reason,created_at "
            "FROM rejection_logs WHERE created_at>=? ORDER BY id DESC", (since,)
        ).fetchall()]
        low_stock = [dict(r) for r in db.execute(
            "SELECT id,name,category,stock FROM foods WHERE stock<=5 ORDER BY stock ASC"
        ).fetchall()]
    return {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "window_hours": 24,
        "total_imports": len(imports),
        "total_rejections": len(rejections),
        "low_stock_items": low_stock,
        "imports": imports,
        "rejections": rejections,
    }

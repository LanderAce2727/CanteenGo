"""Compatibility adapters for the classmate's signed CSV/XML and student-directory CLI."""
from datetime import datetime, timezone
import csv
import hashlib
import hmac
import io
import json
import os
from pathlib import Path
import re
import secrets
import time
import uuid
from urllib.parse import urlsplit
from xml.etree import ElementTree as ET

import httpx

from .automation import folder_lock
from .database import connect, begin_order_write
from .imports import MAX_BYTES, MAX_ROWS, cents, sku, text as clean_text
from .security import password_hash

ALLOWED_CATEGORIES = {"Meals", "Snacks", "Drinks", "Desserts"}
STUDENT_ID_PATTERN = re.compile(r"^[0-9]{4}-[0-9]{4,5}$")
SAFE_FILE = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.-]{0,120}$")


def get_hmac_secret() -> bytes:
    secret = os.getenv("CANTEENGO_HMAC_SECRET", "").encode()
    if len(secret) < 32:
        raise ValueError("Configure a private CANTEENGO_HMAC_SECRET of at least 32 bytes")
    return secret


def compute_sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def sign_manifest(manifest_id, source_file, source_type, file_hash, timestamp):
    payload = f"{manifest_id}|{source_file}|{source_type}|{file_hash}|{timestamp}".encode()
    return hmac.new(get_hmac_secret(), payload, hashlib.sha256).hexdigest()


def verify_manifest(manifest, raw_bytes):
    required = {"manifest_id", "source_file", "source_type", "file_hash", "timestamp", "signature"}
    if not isinstance(manifest, dict) or set(manifest) != required:
        return False, "Invalid manifest fields"
    if not isinstance(raw_bytes, bytes) or not 0 < len(raw_bytes) <= MAX_BYTES:
        return False, "Empty or oversized payload"
    if not isinstance(manifest["source_file"], str) or not SAFE_FILE.fullmatch(manifest["source_file"]):
        return False, "Unsafe source filename"
    if not isinstance(manifest["manifest_id"], str) or not re.fullmatch(r"[A-Za-z0-9_-]{3,80}", manifest["manifest_id"]):
        return False, "Invalid manifest identifier"
    if manifest["source_type"] not in ("csv_inventory", "xml_catalog"):
        return False, "Unsupported source type"
    timestamp = manifest["timestamp"]
    if type(timestamp) is not int or abs(int(time.time()) - timestamp) > 300:
        return False, "Expired manifest timestamp"
    if any(not isinstance(manifest[field], str) or not re.fullmatch(r"[0-9a-f]{64}", manifest[field])
           for field in ("file_hash", "signature")):
        return False, "Invalid digest or signature"
    actual_hash = compute_sha256(raw_bytes)
    if not hmac.compare_digest(actual_hash, manifest["file_hash"]):
        return False, "File SHA-256 hash mismatch"
    try:
        expected = sign_manifest(manifest["manifest_id"], manifest["source_file"],
                                 manifest["source_type"], actual_hash, timestamp)
    except ValueError:
        return False, "Integration signing is not configured"
    if not hmac.compare_digest(expected, manifest["signature"]):
        return False, "Invalid HMAC signature"
    return True, "OK"


def _log_rejection(db, manifest_id, source_file, row_num, raw_record, reason, now):
    # Keep the legacy schema but never persist raw directory/student data.
    db.execute("INSERT INTO rejection_logs(manifest_id,source_file,row_number,raw_record,reason,created_at) "
               "VALUES (?,?,?,'',?,?)", (manifest_id, source_file, row_num, reason, now))


def _log_import(db, manifest_id, source_file, source_type, status, accepted, rejected, now):
    db.execute("INSERT INTO import_logs(manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at) "
               "VALUES (?,?,?,?,?,?,?)", (manifest_id, source_file, source_type, status, accepted, rejected, now))


def process_signed_import(db_path, manifest, raw_bytes, actor_id=None):
    now = int(time.time())
    metadata = manifest if isinstance(manifest, dict) else {}
    manifest_id = str(metadata.get("manifest_id", "UNKNOWN"))[:80]
    source_file = str(metadata.get("source_file", "unknown"))[:121]
    source_type = str(metadata.get("source_type", "unknown"))[:40]
    valid, reason = verify_manifest(manifest, raw_bytes)
    if not valid:
        with connect(db_path) as db:
            _log_rejection(db, manifest_id, source_file, 0, "", reason, now)
            _log_import(db, manifest_id, source_file, source_type, "REJECTED_SECURITY", 0, 1, now)
        return {"status": "REJECTED_SECURITY", "reason": reason, "accepted": 0, "rejected": 1}
    try:
        document = raw_bytes.decode("utf-8-sig")
        if source_type == "csv_inventory":
            reader = csv.DictReader(io.StringIO(document, newline=""))
            if reader.fieldnames != ["item_code", "restock_qty"]:
                raise ValueError()
            records = list(reader)
        else:
            if "<!DOCTYPE" in document.upper() or "<!ENTITY" in document.upper():
                raise ValueError()
            root = ET.fromstring(document)
            if root.tag != "catalog" or any(node.tag != "item" for node in root):
                raise ValueError()
            records = list(root)
        if not 1 <= len(records) <= MAX_ROWS:
            raise ValueError()
    except (ValueError, UnicodeError, csv.Error, ET.ParseError):
        with connect(db_path) as db:
            _log_rejection(db, manifest_id, source_file, 0, "", "Invalid source document", now)
            _log_import(db, manifest_id, source_file, source_type, "FAILED_VALIDATION", 0, 1, now)
        return {"status": "FAILED_VALIDATION", "accepted": 0, "rejected": 1}
    accepted = rejected = 0
    digest = compute_sha256(raw_bytes)
    with connect(db_path) as db:
        begin_order_write(db)
        if db.execute("SELECT 1 FROM used_manifests WHERE manifest_id=? OR file_hash=?",
                      (manifest_id, digest)).fetchone():
            _log_rejection(db, manifest_id, source_file, 0, "", "Replay rejected", now)
            _log_import(db, manifest_id, source_file, source_type, "REJECTED_REPLAY", 0, 1, now)
            return {"status": "REJECTED_REPLAY", "accepted": 0, "rejected": 1}
        db.execute("INSERT INTO used_manifests VALUES (?,?,?)", (manifest_id, digest, now))
        seen = set()
        for index, row in enumerate(records, 1):
            db.execute("SAVEPOINT legacy_record")
            try:
                if source_type == "csv_inventory":
                    if set(row) != {"item_code", "restock_qty"}:
                        raise ValueError()
                    food_id = sku(row["item_code"])
                    quantity = row["restock_qty"]
                    if not isinstance(quantity, str) or not quantity.strip().isdigit() or not 1 <= int(quantity) <= 10000:
                        raise ValueError()
                    quantity = int(quantity)
                else:
                    if len(row) or set(row.attrib) - {"id", "name", "description", "category", "price_pesos", "stock", "emoji"}:
                        raise ValueError()
                    food_id = sku(row.get("id"))
                    name = clean_text(row.get("name"), 80)
                    description = clean_text(row.get("description", "Imported menu item"), 500)
                    category = clean_text(row.get("category"), 40).title()
                    emoji = clean_text(row.get("emoji", "🍽"), 12)
                    price = cents(row.get("price_pesos"))
                    stock = int(row.get("stock", "-1"))
                    if category not in ALLOWED_CATEGORIES or not 0 <= stock <= 10000:
                        raise ValueError()
                if food_id in seen:
                    raise ValueError()
                seen.add(food_id)
                if source_type == "csv_inventory":
                    updated = db.execute("UPDATE foods SET stock=stock+? WHERE id=? AND stock+?<=10000",
                                         (quantity, food_id, quantity)).rowcount
                    if updated != 1:
                        raise ValueError()
                else:
                    # Signed legacy catalog can add new items but never overwrite existing stock/prices.
                    if db.execute("SELECT 1 FROM foods WHERE id=?", (food_id,)).fetchone():
                        raise ValueError()
                    db.execute("INSERT INTO foods VALUES (?,?,?,?,?,?,?)",
                               (food_id, name, description, category, price, emoji, stock))
                accepted += 1
            except (ValueError, TypeError, OverflowError):
                db.execute("ROLLBACK TO SAVEPOINT legacy_record")
                rejected += 1
                _log_rejection(db, manifest_id, source_file, index, "", "Invalid, duplicate or unavailable record", now)
            db.execute("RELEASE SAVEPOINT legacy_record")
        status = "SUCCESS" if not rejected else ("PARTIAL" if accepted else "FAILED_VALIDATION")
        _log_import(db, manifest_id, source_file, source_type, status, accepted, rejected, now)
        if actor_id is not None:
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,?,?,?)",
                       (actor_id, "DATA_IMPORT_" + status, manifest_id, now))
    return {"status": status, "manifest_id": manifest_id, "accepted": accepted, "rejected": rejected}


def sync_student_directory_api(db_path, api_url, actor_id=None, transport=None):
    now = int(time.time())
    manifest_id = "API-STUDENTS-" + uuid.uuid4().hex
    uri = urlsplit(api_url)
    if uri.scheme != "https" or not uri.hostname or uri.username or uri.password or uri.fragment:
        raise ValueError("Student directory requires a configured HTTPS URL")
    try:
        with httpx.Client(timeout=8, follow_redirects=False, transport=transport) as client:
            with client.stream("GET", api_url) as response:
                response.raise_for_status()
                payload_bytes = bytearray()
                for chunk in response.iter_bytes():
                    payload_bytes.extend(chunk)
                    if len(payload_bytes) > MAX_BYTES:
                        raise ValueError()
            payload = json.loads(payload_bytes)
        records = payload.get("students") if isinstance(payload, dict) else payload
        if not isinstance(records, list) or not 1 <= len(records) <= MAX_ROWS:
            raise ValueError()
    except (httpx.HTTPError, ValueError):
        with connect(db_path) as db:
            _log_rejection(db, manifest_id, "student_directory", 0, "", "Directory service unavailable or invalid", now)
            _log_import(db, manifest_id, "student_directory", "json_api", "FAILED_UPSTREAM", 0, 1, now)
        return {"status": "FAILED_UPSTREAM", "accepted": 0, "rejected": 1}
    accepted = rejected = 0
    with connect(db_path) as db:
        begin_order_write(db)
        for index, item in enumerate(records, 1):
            if (not isinstance(item, dict) or not isinstance(item.get("student_id"), str)
                    or not STUDENT_ID_PATTERN.fullmatch(item["student_id"])
                    or item.get("role", "student") not in ("student", "undergraduate")
                    or item.get("status", "active") != "active"):
                rejected += 1
                _log_rejection(db, manifest_id, "student_directory", index, "", "Directory record rejected", now)
                continue
            # Directory data cannot grant privileged roles or a shared/default password.
            db.execute("INSERT INTO users(username,password_hash,role) VALUES (?,?,'student') "
                       "ON CONFLICT(username) DO NOTHING",
                       (item["student_id"], password_hash(secrets.token_urlsafe(32))))
            accepted += 1
        status = "SUCCESS" if not rejected else ("PARTIAL" if accepted else "FAILED_VALIDATION")
        _log_import(db, manifest_id, "student_directory", "json_api", status, accepted, rejected, now)
        if actor_id is not None:
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,?,?,?)",
                       (actor_id, "STUDENT_API_SYNC_" + status, manifest_id, now))
    return {"status": status, "manifest_id": manifest_id, "accepted": accepted, "rejected": rejected}


def run_drop_folder_pipeline(db_path, drop_dir):
    drop_dir = Path(drop_dir)
    if drop_dir.is_symlink():
        raise ValueError("Symlink inbox forbidden")
    drop_dir.mkdir(parents=True, exist_ok=True)
    results = []
    with folder_lock(drop_dir):
        for manifest_file in sorted(drop_dir.glob("*.manifest.json")):
            if manifest_file.is_symlink():
                continue
            try:
                with manifest_file.open("rb") as stream:
                    raw_manifest = stream.read(65537)
                if len(raw_manifest) > 65536:
                    raise ValueError()
                manifest = json.loads(raw_manifest)
            except (ValueError, UnicodeError):
                manifest = {}
            filename = manifest.get("source_file") if isinstance(manifest, dict) else None
            source = drop_dir / filename if isinstance(filename, str) and SAFE_FILE.fullmatch(filename) else None
            if source and source.is_symlink():
                source = None
            if source and source.is_file():
                with source.open("rb") as stream:
                    raw = stream.read(MAX_BYTES + 1)
            else:
                raw = b""
            outcome = process_signed_import(db_path, manifest, raw)
            bucket = "archive" if outcome["status"] in ("SUCCESS", "PARTIAL") else "rejected"
            destination = drop_dir / bucket
            if destination.is_symlink():
                raise ValueError("Symlink archive forbidden")
            destination.mkdir(exist_ok=True)
            prefix = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ") + "_" + uuid.uuid4().hex
            if source and source.is_file():
                archived_data = destination / (prefix + "_" + source.name)
                source.rename(archived_data)
            else:
                archived_data = None
            manifest_file.rename(destination / (prefix + "_" + manifest_file.name))
            with connect(db_path) as db:
                db.execute("UPDATE import_logs SET archive_path=? WHERE manifest_id=?",
                           (str(archived_data) if archived_data else "", str(manifest.get("manifest_id", "UNKNOWN")) if isinstance(manifest, dict) else "UNKNOWN"))
            outcome["archived_to"] = str(archived_data) if archived_data else ""
            results.append(outcome)
    return results


def generate_daily_summary(db_path):
    since = int(time.time()) - 86400
    with connect(db_path) as db:
        imports = [dict(row) for row in db.execute(
            "SELECT manifest_id,source_file,source_type,status,accepted_count,rejected_count,created_at "
            "FROM import_logs WHERE created_at>=? ORDER BY id DESC", (since,))]
        rejections = [dict(row) for row in db.execute(
            "SELECT manifest_id,source_file,row_number,reason,created_at "
            "FROM rejection_logs WHERE created_at>=? ORDER BY id DESC", (since,))]
        low_stock = [dict(row) for row in db.execute(
            "SELECT id,name,category,stock FROM foods WHERE stock<=5 ORDER BY stock")]
    return {"generated_at": datetime.now(timezone.utc).isoformat(), "window_hours": 24,
            "total_imports": len(imports), "total_rejections": len(rejections), "low_stock_items": low_stock,
            "imports": imports, "rejections": rejections}

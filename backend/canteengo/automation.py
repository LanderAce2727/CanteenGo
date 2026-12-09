"""Explicit opt-in worker; no scheduler is started by the web application."""
import argparse
from contextlib import contextmanager
import base64
import hmac
import uuid
import csv
from datetime import datetime, time as day_time, timedelta, timezone
import hashlib
import io
import json
import os
from pathlib import Path
import time
from urllib.parse import urlsplit
from xml.etree.ElementTree import Element, SubElement, tostring
import httpx
from .database import connect, begin_order_write
from .imports import SignedImport, ImportFailure, process, configured_keys, signature, log_failure
from .migrations import require_schema

# Philippine business time is UTC+08:00; no optional Windows tzdata dependency.
BUSINESS_ZONE = timezone(timedelta(hours=8), name="Asia/Manila")

def run_once(path, key, operation, now=None, retry_seconds=60):
    """Durable lease and completion key prevent duplicate execution across workers."""
    now = int(time.time()) if now is None else now
    with connect(path) as db:
        begin_order_write(db)
        old = db.execute("SELECT * FROM job_runs WHERE job_key=?", (key,)).fetchone()
        if old and (old["status"] == "COMPLETED" or old["lease_until"] > now or old["attempts"] >= 3):
            return False
        attempts = old["attempts"] + 1 if old else 1
        db.execute("INSERT INTO job_runs VALUES (?,'RUNNING',?,?,?,'') ON CONFLICT(job_key) DO UPDATE SET "
                   "status='RUNNING',attempts=excluded.attempts,lease_until=excluded.lease_until,"
                   "updated_at=excluded.updated_at,error=''", (key, attempts, now + 300, now))
        db.execute("INSERT INTO job_events VALUES (?,?,'RUNNING',?,?,'')", (uuid.uuid4().hex, key, attempts, now))
    try:
        operation()
    except Exception:
        with connect(path) as db:
            db.execute("UPDATE job_runs SET status='FAILED',lease_until=?,updated_at=?,error=? WHERE job_key=?",
                       (now + retry_seconds * attempts, now, "Job failed; inspect source configuration", key))
            db.execute("INSERT INTO job_events VALUES (?,?,'FAILED',?,?,?)",
                       (uuid.uuid4().hex, key, attempts, now, "Job failed; inspect source configuration"))
        return False
    with connect(path) as db:
        db.execute("UPDATE job_runs SET status='COMPLETED',lease_until=0,updated_at=? WHERE job_key=?", (now, key))
        db.execute("INSERT INTO job_events VALUES (?,?,'COMPLETED',?,?,'')", (uuid.uuid4().hex, key, attempts, now))
    return True

def daily_summary(path, day):
    """Completed mobile orders and independent cash counter sales only; no PII."""
    zone = BUSINESS_ZONE
    start = int(datetime.combine(day, day_time(), zone).timestamp())
    end = int(datetime.combine(day + timedelta(days=1), day_time(), zone).timestamp())
    with connect(path) as db:
        mobile = db.execute("SELECT COUNT(*) AS count,COALESCE(SUM(o.total_centavos),0) AS total "
                            "FROM orders o JOIN pickup_codes p ON p.order_number=o.number "
                            "WHERE o.status='COMPLETED' AND p.paid_at>=? AND p.paid_at<?", (start, end)).fetchone()
        counter = db.execute("SELECT COUNT(*) AS count,COALESCE(SUM(total_centavos),0) AS total "
                             "FROM counter_sales WHERE sold_at>=? AND sold_at<?", (start, end)).fetchone()
        rejected = db.execute("SELECT COALESCE(SUM(rejected),0) AS count FROM import_runs "
                              "WHERE created_at>=? AND created_at<?", (start, end)).fetchone()["count"]
        low = db.execute("SELECT id,stock FROM foods WHERE stock<=5 ORDER BY id").fetchall()
        security_events = db.execute("SELECT COUNT(*) AS count FROM import_events WHERE created_at>=? AND created_at<?",
                                     (start, end)).fetchone()["count"]
        failed = db.execute("SELECT COUNT(*) AS count FROM job_events WHERE status='FAILED' "
                            "AND created_at>=? AND created_at<?", (start, end)).fetchone()["count"]
    return {"day": day.isoformat(), "mobile_orders": mobile["count"], "counter_sales": counter["count"],
            "sales_centavos": mobile["total"] + counter["total"], "rejected_records": rejected,
            "failed_jobs": failed, "rejected_imports": security_events, "low_stock": [dict(row) for row in low],
            "legacy_note": "Legacy completions without payment timestamps are excluded"}

def summary_bytes(summary, format):
    if format == "json":
        return json.dumps(summary, sort_keys=True, indent=2).encode()
    flat = {key: json.dumps(value) if isinstance(value, list) else value for key, value in summary.items()}
    if format == "csv":
        output = io.StringIO(newline="")
        writer = csv.DictWriter(output, fieldnames=list(flat))
        writer.writeheader()
        writer.writerow(flat)
        return output.getvalue().encode()
    if format != "xml":
        raise ValueError("Unsupported report format")
    root = Element("daily_summary")
    for key, value in flat.items():
        SubElement(root, key).text = str(value)
    return tostring(root, encoding="utf-8", xml_declaration=True)

def write_summary(path, directory, day):
    directory = Path(directory)
    directory.mkdir(parents=True, exist_ok=True)
    summary = daily_summary(path, day)
    for format in ("json", "csv", "xml"):
        destination = directory / f"daily-{day.isoformat()}.{format}"
        temporary = destination.with_suffix("." + uuid.uuid4().hex + ".tmp")
        temporary.write_bytes(summary_bytes(summary, format))
        temporary.replace(destination)

@contextmanager
def folder_lock(directory):
    """OS lock releases on process exit, allowing crash recovery without stale lock deletion."""
    lock_path = Path(directory) / ".worker.lock"
    if lock_path.is_symlink():
        raise ValueError("Symlink lock is forbidden")
    with lock_path.open("a+b") as lock:
        if lock.tell() == 0:
            lock.write(b"0")
            lock.flush()
        lock.seek(0)
        if os.name == "nt":
            import msvcrt
            msvcrt.locking(lock.fileno(), msvcrt.LK_NBLCK, 1)
        else:
            import fcntl
            fcntl.flock(lock.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
        try:
            yield
        finally:
            lock.seek(0)
            if os.name == "nt":
                msvcrt.locking(lock.fileno(), msvcrt.LK_UNLCK, 1)
            else:
                fcntl.flock(lock.fileno(), fcntl.LOCK_UN)

def process_folder(path, directory, keys, now=None):
    if Path(directory).is_symlink():
        raise ValueError("Symlink inbox is forbidden")
    with folder_lock(directory):
        return _process_folder(path, directory, keys, now)

def _process_folder(path, directory, keys, now=None):
    """Claim signed bundles; recover a crash between database commit and archiving."""
    if Path(directory).is_symlink():
        raise ValueError("Symlink inbox is forbidden")
    root = Path(directory).resolve()
    if not root.is_dir():
        raise ValueError("Import inbox must exist")
    for name in ("processing", "archive", "rejected"):
        folder = root / name
        if folder.is_symlink():
            raise ValueError("Symlink directories are forbidden")
        folder.mkdir(exist_ok=True)
    for source in sorted(root.glob("*.bundle.json")):
        if source.is_symlink() or not source.is_file():
            continue
        claimed = root / "processing" / source.name
        try:
            if claimed.exists():
                continue
            source.rename(claimed)
        except FileNotFoundError:
            continue
    for claimed in sorted((root / "processing").glob("*.bundle.json")):
        if claimed.is_symlink() or not claimed.is_file():
            continue
        try:
            with claimed.open("rb") as stream:
                raw = stream.read(1500001)
            if len(raw) > 1500000:
                raise ImportFailure("Bundle too large")
            envelope = SignedImport.model_validate_json(raw)
            # An archived retry must match a previously authenticated payload exactly.
            payload = base64.b64decode(envelope.payload_base64, validate=True)
            digest = hashlib.sha256(payload).hexdigest()
            with connect(path) as db:
                previous = db.execute("SELECT digest,kind FROM import_runs WHERE source=? AND nonce=?",
                                      (envelope.source, envelope.nonce)).fetchone()
            if previous:
                if previous["digest"] != digest or previous["kind"] != envelope.kind:
                    raise ImportFailure("Replay mismatch")
                key = keys.get((envelope.source, envelope.kind))
                if not key or not hmac.compare_digest(
                    signature(key, envelope.source, envelope.kind, envelope.timestamp, envelope.nonce, payload),
                    envelope.signature):
                    raise ImportFailure("Invalid recovery signature")
            else:
                process(path, envelope, keys, now)
            bucket = "archive"
        except ValueError:
            log_failure(path, "drop_folder", "bundle", "Signed bundle rejected")
            bucket = "rejected"
        # Hash incrementally; an oversized rejected file must not be read into memory.
        hasher = hashlib.sha256()
        with claimed.open("rb") as stream:
            for chunk in iter(lambda: stream.read(65536), b""):
                hasher.update(chunk)
        suffix = hasher.hexdigest()
        destination = root / bucket / (suffix + ".bundle.json")
        claimed.replace(destination)

def sync_catalog(path, url, keys, client=None):
    uri = urlsplit(url)
    if uri.scheme != "https" or not uri.hostname or uri.username or uri.password or uri.fragment:
        raise ValueError("Catalog requires a configured HTTPS endpoint")
    # The URL is trusted deployment configuration, never supplied through a public API.
    def fetch(connection):
        with connection.stream("GET", url) as response:
            response.raise_for_status()
            chunks = bytearray()
            for chunk in response.iter_bytes():
                chunks.extend(chunk)
                if len(chunks) > 1500000:
                    raise ImportFailure("Catalog response too large")
        envelope = SignedImport.model_validate_json(chunks)
        if envelope.kind != "catalog_json":
            raise ImportFailure("Expected catalog source")
        return process(path, envelope, keys)
    if client is not None:
        return fetch(client)
    with httpx.Client(timeout=httpx.Timeout(75, connect=10), follow_redirects=False) as connection:
        return fetch(connection)

def main():
    parser = argparse.ArgumentParser(description="Run opt-in imports and daily summaries against an explicit local/test target")
    target = parser.add_mutually_exclusive_group(required=True)
    target.add_argument("--sqlite")
    target.add_argument("--test-postgres", action="store_true")
    parser.add_argument("--inbox", required=True)
    parser.add_argument("--reports", required=True)
    parser.add_argument("--interval", type=int, default=3600)
    parser.add_argument("--once", action="store_true")
    args = parser.parse_args()
    if not 60 <= args.interval <= 86400:
        parser.error("Interval must be 60–86400 seconds")
    path = os.environ.get("TEST_DATABASE_URL") if args.test_postgres else args.sqlite
    if not path:
        parser.error("Explicit database target required")
    require_schema(path)
    keys = configured_keys()
    while True:
        now = int(time.time())
        day = datetime.now(BUSINESS_ZONE).date() - timedelta(days=1)
        slot = str(now // args.interval)
        job_keys = ["inbox:" + slot]
        run_once(path, job_keys[-1], lambda: process_folder(path, args.inbox, keys))
        url = os.environ.get("CANTEENGO_CATALOG_URL")
        if url:
            job_keys.append("catalog:" + slot)
            run_once(path, job_keys[-1], lambda: sync_catalog(path, url, keys))
        # Refresh yesterday after imports; late arrivals update the next scheduled snapshot.
        job_keys.append("daily:" + day.isoformat() + ":" + slot)
        run_once(path, job_keys[-1], lambda: write_summary(path, args.reports, day))
        if args.once:
            with connect(path) as db:
                failed = any(db.execute("SELECT status FROM job_runs WHERE job_key=?", (key,)).fetchone()["status"]
                             == "FAILED" for key in job_keys)
            if failed:
                raise SystemExit(1)
            break
        # Retry failed jobs within the current schedule window without repeating completed work.
        time.sleep(min(60, args.interval))

if __name__ == "__main__":
    main()

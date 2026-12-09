"""Signed independent source adapters. Payloads are bounded; rejected raw data is never logged."""
import base64
import csv
from datetime import datetime
from decimal import Decimal, InvalidOperation
import hashlib
import hmac
import io
import json
import os
import re
import time
import uuid
from xml.etree import ElementTree
from fastapi import Depends, HTTPException
from pydantic import BaseModel, ConfigDict, Field
from .database import connect, begin_order_write

MAX_BYTES = 1024 * 1024
MAX_ROWS = 1000
KINDS = {"catalog_json", "supplier_csv", "counter_xml"}
IDENTIFIER = re.compile(r"^[a-z0-9][a-z0-9_-]{0,39}$")

class ImportFailure(ValueError):
    pass

class SignedImport(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    source: str = Field(pattern=r"^[a-z0-9][a-z0-9_-]{0,39}$")
    kind: str = Field(pattern=r"^(catalog_json|supplier_csv|counter_xml)$")
    timestamp: int
    nonce: str = Field(pattern=r"^[A-Za-z0-9_-]{8,80}$")
    payload_base64: str = Field(max_length=1400000)
    signature: str = Field(pattern=r"^[a-f0-9]{64}$")

def signature(key, source, kind, timestamp, nonce, payload):
    digest = hashlib.sha256(payload).hexdigest()
    message = f"{source}\n{kind}\n{timestamp}\n{nonce}\n{digest}".encode()
    return hmac.new(key, message, hashlib.sha256).hexdigest()

def verify(envelope, keys, now):
    if len(envelope.payload_base64) > 1400000:
        raise ImportFailure("Payload too large")
    try:
        payload = base64.b64decode(envelope.payload_base64, validate=True)
    except ValueError:
        raise ImportFailure("Invalid base64 payload")
    if not payload or len(payload) > MAX_BYTES:
        raise ImportFailure("Empty or oversized payload")
    key = keys.get((envelope.source, envelope.kind))
    if not key or len(key) < 32:
        raise ImportFailure("Source is not configured")
    if abs(now - envelope.timestamp) > 300:
        raise ImportFailure("Signature timestamp expired")
    expected = signature(key, envelope.source, envelope.kind, envelope.timestamp, envelope.nonce, payload)
    if not hmac.compare_digest(expected, envelope.signature):
        raise ImportFailure("Invalid signature")
    return payload

def text(value, maximum=200):
    if not isinstance(value, str):
        raise ValueError("Expected text")
    value = value.strip()
    if not value or len(value) > maximum or any(ord(c) < 32 for c in value):
        raise ValueError("Invalid text field")
    return value

def sku(value):
    value = text(value, 40).lower()
    if not IDENTIFIER.fullmatch(value):
        raise ValueError("Invalid SKU")
    return value

def integer(value, maximum=10000):
    if isinstance(value, bool) or not re.fullmatch(r"[0-9]+", str(value)):
        raise ValueError("Expected positive integer")
    result = int(value)
    if not 1 <= result <= maximum:
        raise ValueError("Integer outside allowed range")
    return result

def cents(value):
    if isinstance(value, bool) or not isinstance(value, (str, int, float, Decimal)):
        raise ValueError("Invalid price")
    try:
        amount = Decimal(str(value))
        if not amount.is_finite() or amount <= 0 or amount > 100000 or amount * 100 != (amount * 100).to_integral_value():
            raise ValueError("Price requires at most two decimal places")
        return int(amount * 100)
    except InvalidOperation:
        raise ValueError("Invalid price")

def records(kind, payload):
    try:
        content = payload.decode("utf-8-sig")
        if kind == "catalog_json":
            def unique(pairs):
                result = {}
                for key, value in pairs:
                    if key in result:
                        raise ValueError("Duplicate JSON field")
                    result[key] = value
                return result
            document = json.loads(content, object_pairs_hook=unique)
            if not isinstance(document, dict) or set(document) != {"items"} or not isinstance(document["items"], list):
                raise ValueError("Expected items array")
            rows = document["items"]
        elif kind == "supplier_csv":
            reader = csv.DictReader(io.StringIO(content, newline=""))
            if reader.fieldnames != ["delivery_id", "sku", "servings"]:
                raise ValueError("Invalid CSV headers")
            rows = list(reader)
        elif kind == "counter_xml":
            # UTF-8 only; disallow entity/DTD expansion before parsing.
            if "<!DOCTYPE" in content.upper() or "<!ENTITY" in content.upper():
                raise ValueError("XML declarations are forbidden")
            root = ElementTree.fromstring(content)
            if root.tag != "sales" or root.attrib:
                raise ValueError("Expected sales root")
            rows = []
            for node in root:
                if node.tag != "sale" or set(node.attrib) != {"id"}:
                    raise ValueError("Invalid sale element")
                row = {"id": node.attrib["id"]}
                for child in node:
                    if child.tag in row or child.attrib or len(child):
                        raise ValueError("Invalid or repeated XML field")
                    row[child.tag] = child.text
                rows.append(row)
        else:
            raise ValueError("Unknown source kind")
        if not 1 <= len(rows) <= MAX_ROWS:
            raise ValueError("Expected 1–1000 records")
        return rows
    except (ValueError, UnicodeError, csv.Error, ElementTree.ParseError, RecursionError):
        raise ImportFailure("Invalid source document")

def normalize(kind, row):
    if not isinstance(row, dict):
        raise ValueError("Expected record")
    expected = {
        "catalog_json": {"sku", "title", "description", "category", "price"},
        "supplier_csv": {"delivery_id", "sku", "servings"},
        "counter_xml": {"id", "sku", "quantity", "unit_price", "sold_at"},
    }[kind]
    if set(row) != expected:
        raise ValueError("Unexpected or missing fields")
    food_id = sku(row["sku"])
    if kind == "catalog_json":
        return {"id": food_id, "name": text(row["title"], 80),
                "description": text(row["description"], 500),
                "category": text(row["category"], 40).title(), "price": cents(row["price"])}
    if kind == "supplier_csv":
        return {"id": text(row["delivery_id"], 80), "food": food_id, "quantity": integer(row["servings"])}
    sold_at = datetime.fromisoformat(text(row["sold_at"], 40).replace("Z", "+00:00"))
    if sold_at.tzinfo is None:
        raise ValueError("Sale timestamp requires timezone")
    return {"id": text(row["id"], 80), "food": food_id, "quantity": integer(row["quantity"], 99),
            "price": cents(row["unit_price"]), "sold_at": int(sold_at.timestamp())}

def process(path, envelope, keys, now=None):
    try:
        return _process(path, envelope, keys, now)
    except ImportFailure as error:
        log_failure(path, envelope.source, envelope.kind, str(error), now)
        raise

def _process(path, envelope, keys, now=None):
    now = int(time.time()) if now is None else now
    payload = verify(envelope, keys, now)
    rows = records(envelope.kind, payload)
    run_id = uuid.uuid4().hex
    digest = hashlib.sha256(payload).hexdigest()
    accepted = rejected = skipped = 0
    with connect(path) as db:
        begin_order_write(db)
        if db.execute("SELECT 1 FROM import_runs WHERE source=? AND nonce=?",
                      (envelope.source, envelope.nonce)).fetchone():
            raise ImportFailure("Replay rejected")
        db.execute("INSERT INTO import_runs VALUES (?,?,?,?,?,'PROCESSING',0,0,0,?)",
                   (run_id, envelope.source, envelope.kind, envelope.nonce, digest, now))
        seen = set()
        for index, raw in enumerate(rows, 1):
            db.execute("SAVEPOINT import_record")
            try:
                row = normalize(envelope.kind, raw)
                if row["id"] in seen:
                    raise ValueError("Duplicate record in document")
                seen.add(row["id"])
                record_hash = hashlib.sha256(json.dumps(row, sort_keys=True).encode()).hexdigest()
                record_id = envelope.kind + ":" + row["id"]
                old = db.execute("SELECT digest FROM external_records WHERE source=? AND external_id=?",
                                 (envelope.source, record_id)).fetchone()
                if old and old["digest"] == record_hash:
                    skipped += 1
                    db.execute("RELEASE SAVEPOINT import_record")
                    continue
                if old and envelope.kind != "catalog_json":
                    raise ValueError("Existing record has different content")
                if envelope.kind == "catalog_json":
                    # Stage partner catalog separately: never overwrite internal prices or inventory.
                    db.execute("INSERT INTO external_catalog VALUES (?,?,?,?,?,?,?) ON CONFLICT(source,sku) "
                               "DO UPDATE SET name=excluded.name,description=excluded.description,"
                               "category=excluded.category,price_centavos=excluded.price_centavos,synced_at=excluded.synced_at",
                               (envelope.source, row["id"], row["name"], row["description"], row["category"], row["price"], now))
                else:
                    food = db.execute("SELECT stock FROM foods WHERE id=?", (row["food"],)).fetchone()
                    if not food:
                        raise ValueError("Unknown SKU")
                    if envelope.kind == "supplier_csv":
                        if food["stock"] + row["quantity"] > 10000:
                            raise ValueError("Stock would exceed limit")
                        db.execute("UPDATE foods SET stock=stock+? WHERE id=?", (row["quantity"], row["food"]))
                    else:
                        if row["sold_at"] > now + 300:
                            raise ValueError("Sale timestamp is in the future")
                        if food["stock"] < row["quantity"]:
                            raise ValueError("Insufficient stock for counter sale")
                        db.execute("UPDATE foods SET stock=stock-? WHERE id=?", (row["quantity"], row["food"]))
                        db.execute("INSERT INTO counter_sales VALUES (?,?,?,?,?,?)",
                                   (envelope.source, row["id"], row["food"], row["quantity"],
                                    row["price"] * row["quantity"], row["sold_at"]))
                db.execute("INSERT INTO external_records VALUES (?,?,?) ON CONFLICT(source,external_id) "
                           "DO UPDATE SET digest=excluded.digest", (envelope.source, record_id, record_hash))
                accepted += 1
            except (ValueError, TypeError, KeyError, OverflowError):
                db.execute("ROLLBACK TO SAVEPOINT import_record")
                rejected += 1
                # Store row number and generic category, never raw supplier/customer data.
                db.execute("INSERT INTO import_rejections VALUES (?,?,?)", (run_id, index, "Record validation failed"))
            db.execute("RELEASE SAVEPOINT import_record")
        status = "PARTIAL" if rejected else "COMPLETED"
        db.execute("UPDATE import_runs SET status=?,accepted=?,rejected=?,skipped=? WHERE id=?",
                   (status, accepted, rejected, skipped, run_id))
    return {"id": run_id, "status": status, "accepted": accepted, "rejected": rejected, "skipped": skipped}

def log_failure(path, source, kind, reason, now=None):
    with connect(path) as db:
        db.execute("INSERT INTO import_events VALUES (?,?,?,?,?)",
                   (uuid.uuid4().hex, source, kind, reason, int(time.time()) if now is None else now))

def configured_keys():
    # Object keys are source/kind; values are independent 32+ byte secrets.
    try:
        document = json.loads(os.environ.get("CANTEENGO_IMPORT_KEYS", "{}"))
        if not isinstance(document, dict):
            raise ValueError()
        result = {}
        for name, value in document.items():
            source, kind = name.split("/")
            if not IDENTIFIER.fullmatch(source) or kind not in KINDS or not isinstance(value, str) or len(value.encode()) < 32:
                raise ValueError()
            result[(source, kind)] = value.encode()
        return result
    except (ValueError, TypeError):
        raise RuntimeError("Invalid import key configuration") from None

def install_imports(api, path, admin, keys):
    @api.post("/api/imports")
    def import_data(body: SignedImport, user=Depends(admin)):
        try:
            return process(path, body, keys)
        except ImportFailure as error:
            raise HTTPException(400, str(error))

    @api.get("/api/imports")
    def history(user=Depends(admin)):
        with connect(path) as db:
            return [dict(row) for row in db.execute("SELECT * FROM import_runs ORDER BY created_at DESC,id DESC LIMIT 200")]

    @api.get("/api/catalog/external")
    def catalog(user=Depends(admin)):
        with connect(path) as db:
            return [dict(row) for row in db.execute("SELECT * FROM external_catalog ORDER BY source,sku LIMIT 1000")]

    @api.get("/api/import-events")
    def events(user=Depends(admin)):
        with connect(path) as db:
            return [dict(row) for row in db.execute(
                "SELECT id,source,kind,reason,created_at,NULL AS row_number FROM import_events "
                "UNION ALL SELECT r.run_id,i.source,i.kind,r.reason,i.created_at,r.row_number "
                "FROM import_rejections r JOIN import_runs i ON i.id=r.run_id "
                "ORDER BY created_at DESC LIMIT 200")]

    @api.get("/api/imports/{run_id}/rejections")
    def rejections(run_id: str, user=Depends(admin)):
        with connect(path) as db:
            return [dict(row) for row in db.execute(
                "SELECT row_number,reason FROM import_rejections WHERE run_id=? ORDER BY row_number", (run_id,))]

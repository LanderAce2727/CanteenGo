"""All tests use temporary SQLite files and synthetic users; never DATABASE_URL."""
import base64
from datetime import date
import json
import time
from uuid import uuid4
import pytest
from fastapi.testclient import TestClient
from canteengo.app import create_app
from canteengo.database import initialize, connect
from canteengo.migrations import migrate
from canteengo.imports import SignedImport, signature, process, ImportFailure
from canteengo.automation import run_once, daily_summary, summary_bytes, process_folder, sync_catalog
from canteengo.security import token_hash
import httpx

KEY = b"test-only-signing-key-32-bytes-minimum"
KEYS = {("partner", kind): KEY for kind in ("catalog_json", "supplier_csv", "counter_xml")}

@pytest.fixture
def target(tmp_path):
    path = str(tmp_path / "test.sqlite3")
    initialize(path)
    migrate(path)
    with connect(path) as db:
        for identifier, role in enumerate(("student", "staff", "admin", "student"), 1):
            db.execute("INSERT INTO users(id,username,password_hash,role) VALUES (?,?,?,?)",
                       (identifier, f"user{identifier}", "unused-test-hash", role))
            db.execute("INSERT INTO sessions VALUES (?,?,?)",
                       (token_hash(f"token{identifier}"), identifier, int(time.time()) + 3600))
    return path

@pytest.fixture
def client(target):
    with TestClient(create_app(target, technical_features=True, import_keys=KEYS)) as client:
        yield client

def auth(number=1):
    return {"Authorization": f"Bearer token{number}"}

def envelope(kind, payload, timestamp=None, nonce=None):
    timestamp = int(time.time()) if timestamp is None else timestamp
    nonce = nonce or uuid4().hex
    if isinstance(payload, str):
        payload = payload.encode()
    return SignedImport(source="partner", kind=kind, timestamp=timestamp, nonce=nonce,
                        payload_base64=base64.b64encode(payload).decode(),
                        signature=signature(KEY, "partner", kind, timestamp, nonce, payload))

def food(target):
    with connect(target) as db:
        return dict(db.execute("SELECT * FROM foods ORDER BY id LIMIT 1").fetchone())

def ready(client, target):
    item = food(target)
    response = client.post("/api/orders", headers=auth(), json={
        "customer": "Test Customer", "items": [{"food_id": item["id"], "quantity": 1}], "request_id": str(uuid4())})
    assert response.status_code == 201
    number = response.json()["number"]
    for status in ("PREPARING", "READY"):
        assert client.patch(f"/api/orders/{number}/status", headers=auth(2), json={"status": status}).status_code == 200
    return number

def pin(client, number):
    response = client.post(f"/api/orders/{number}/pickup-pin", headers=auth())
    assert response.status_code == 200
    return response.json()["pin"]

def collect(client, number, value, cash=True, user=2):
    return client.post(f"/api/orders/{number}/collect", headers=auth(user),
                       json={"pin": value, "cash_confirmed": cash})

def test_migration_idempotent_preserves_stock(target):
    before = food(target)
    migrate(target)
    assert food(target) == before

def test_pin_payment_collection(client, target):
    number = ready(client, target)
    value = pin(client, number)
    assert len(value) == 6 and value.isdecimal()
    assert collect(client, number, value).json()["status"] == "COMPLETED"
    with connect(target) as db:
        row = db.execute("SELECT * FROM pickup_codes").fetchone()
        assert row["pin_hash"] != value and row["paid_by"] == 2 and row["redeemed_at"]

def test_no_duplicate_collection(client, target):
    number = ready(client, target)
    value = pin(client, number)
    assert collect(client, number, value).status_code == 200
    assert collect(client, number, value).status_code == 409

def test_cash_required(client, target):
    number = ready(client, target)
    value = pin(client, number)
    assert collect(client, number, value, False).status_code == 422
    assert collect(client, number, value).status_code == 200

def test_student_cannot_redeem(client, target):
    number = ready(client, target)
    assert collect(client, number, pin(client, number), user=1).status_code == 403

def test_owner_only_pin(client, target):
    number = ready(client, target)
    for user in (2, 3, 4):
        assert client.post(f"/api/orders/{number}/pickup-pin", headers=auth(user)).status_code == 404

def test_pin_expiration(client, target):
    number = ready(client, target)
    value = pin(client, number)
    with connect(target) as db:
        db.execute("UPDATE pickup_codes SET expires_at=0")
    assert collect(client, number, value).status_code == 410

def test_attempts_persist_lockout(client, target):
    number = ready(client, target)
    value = pin(client, number)
    wrong = "000000" if value != "000000" else "111111"
    for _ in range(5):
        assert collect(client, number, wrong).status_code == 400
    assert collect(client, number, value).status_code == 429

def test_pin_rotation_cooldown(client, target):
    number = ready(client, target)
    pin(client, number)
    assert client.post(f"/api/orders/{number}/pickup-pin", headers=auth()).status_code == 429

def test_cannot_bypass_pin(client, target):
    number = ready(client, target)
    assert client.patch(f"/api/orders/{number}/status", headers=auth(2), json={"status": "COMPLETED"}).status_code == 409

def test_pin_never_in_order_or_report(client, target):
    number = ready(client, target)
    pin(client, number)
    assert "pin_hash" not in client.get("/api/orders", headers=auth(2)).text
    assert "pin" not in client.get("/api/reports/orders", headers=auth(3)).text

def test_signed_catalog_mapping(target):
    payload = json.dumps({"items": [{"sku": "NEW-FOOD", "title": " New Food ", "description": "Sample",
                                     "category": "meals", "price": "12.50"}]})
    assert process(target, envelope("catalog_json", payload), KEYS)["accepted"] == 1
    with connect(target) as db:
        row = db.execute("SELECT * FROM external_catalog WHERE sku='new-food'").fetchone()
        assert row["price_centavos"] == 1250 and row["category"] == "Meals"
        assert db.execute("SELECT * FROM foods WHERE id='new-food'").fetchone() is None

def test_supplier_stock_and_duplicate_delivery(target):
    item = food(target)
    payload = f"delivery_id,sku,servings\ndelivery-1,{item['id']},3\n"
    assert process(target, envelope("supplier_csv", payload), KEYS)["accepted"] == 1
    assert process(target, envelope("supplier_csv", payload), KEYS)["skipped"] == 1
    assert food(target)["stock"] == item["stock"] + 3

def test_supplier_changed_delivery_rejected(target):
    item = food(target)
    process(target, envelope("supplier_csv", f"delivery_id,sku,servings\nd1,{item['id']},3"), KEYS)
    result = process(target, envelope("supplier_csv", f"delivery_id,sku,servings\nd1,{item['id']},4"), KEYS)
    assert result["rejected"] == 1 and food(target)["stock"] == item["stock"] + 3

def test_record_rejection_does_not_discard_valid_rows(target):
    item = food(target)
    result = process(target, envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2\nb,unknown,1"), KEYS)
    assert result["accepted"] == result["rejected"] == 1
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM import_rejections").fetchone()["n"] == 1

@pytest.mark.parametrize("change", ["tamper", "expired", "future", "unknown"])
def test_signature_failures_no_stock_changes(target, change):
    item = food(target)
    data = envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2")
    keys = KEYS
    if change == "tamper":
        data = data.model_copy(update={"payload_base64": base64.b64encode(b"changed").decode()})
    elif change == "unknown":
        keys = {}
    else:
        data = envelope("supplier_csv", b"valid", timestamp=int(time.time()) + (1000 if change == "future" else -1000))
    with pytest.raises(ImportFailure):
        process(target, data, keys)
    assert food(target) == item

def test_nonce_replay_rejected(target):
    item = food(target)
    data = envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2")
    process(target, data, KEYS)
    with pytest.raises(ImportFailure, match="Replay"):
        process(target, data, KEYS)
    assert food(target)["stock"] == item["stock"] + 2

@pytest.mark.parametrize("kind,payload", [
    ("counter_xml", '<!DOCTYPE sales [<!ENTITY x "boom">]><sales/>'),
    ("supplier_csv", "wrong,headers\na,b"),
    ("catalog_json", '{"items":[],"items":[]}'),
    ("catalog_json", '{"items":"wrong"}'),
])
def test_invalid_documents(target, kind, payload):
    with pytest.raises(ImportFailure):
        process(target, envelope(kind, payload), KEYS)

def test_counter_sales_stock_and_summary(target):
    item = food(target)
    payload = f'<sales><sale id="cash-1"><sku>{item["id"]}</sku><quantity>2</quantity><unit_price>15.50</unit_price><sold_at>2026-12-01T12:00:00+08:00</sold_at></sale></sales>'
    assert process(target, envelope("counter_xml", payload), KEYS)["accepted"] == 1
    assert food(target)["stock"] == item["stock"] - 2
    summary = daily_summary(target, date(2026, 12, 1))
    assert summary["sales_centavos"] == 3100 and summary["counter_sales"] == 1
    for format in ("json", "csv", "xml"):
        output = summary_bytes(summary, format).decode()
        assert "3100" in output and "Test Customer" not in output

def test_counter_sale_cannot_oversell(target):
    item = food(target)
    with connect(target) as db:
        db.execute("UPDATE foods SET stock=0 WHERE id=?", (item["id"],))
    payload = f'<sales><sale id="x"><sku>{item["id"]}</sku><quantity>1</quantity><unit_price>1</unit_price><sold_at>2026-12-01T12:00:00Z</sold_at></sale></sales>'
    assert process(target, envelope("counter_xml", payload), KEYS)["rejected"] == 1
    assert food(target)["stock"] == 0

def test_job_idempotency(target):
    calls = []
    assert run_once(target, "test", lambda: calls.append(1), now=100)
    assert not run_once(target, "test", lambda: calls.append(2), now=1000)
    assert calls == [1]

def test_job_failure_backoff_and_retry(target):
    def fail():
        raise ValueError("sensitive raw input")
    assert not run_once(target, "retry", fail, now=100)
    assert not run_once(target, "retry", lambda: None, now=101)
    assert run_once(target, "retry", lambda: None, now=161)
    with connect(target) as db:
        assert "sensitive" not in str(dict(db.execute("SELECT * FROM job_runs").fetchone()))

def test_file_archive_and_crash_recovery(target, tmp_path):
    inbox = tmp_path / "inbox"
    inbox.mkdir()
    item = food(target)
    data = envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2")
    (inbox / "sample.bundle.json").write_text(data.model_dump_json())
    process_folder(target, inbox, KEYS)
    assert len(list((inbox / "archive").glob("*.json"))) == 1
    (inbox / "processing" / "retry.bundle.json").write_text(data.model_dump_json())
    process_folder(target, inbox, KEYS)
    assert food(target)["stock"] == item["stock"] + 2

def test_tampered_file_archived_as_rejected(target, tmp_path):
    inbox = tmp_path / "inbox"
    inbox.mkdir()
    (inbox / "bad.bundle.json").write_text('{"invalid":true}')
    process_folder(target, inbox, KEYS)
    assert len(list((inbox / "rejected").glob("*.json"))) == 1

def test_admin_import_authorization(client, target):
    item = food(target)
    data = envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2").model_dump()
    for user in (1, 2, 4):
        assert client.post("/api/imports", headers=auth(user), json=data).status_code == 403
    assert client.post("/api/imports", headers=auth(3), json=data).status_code == 200
    assert client.get("/api/imports", headers=auth(3)).json()[0]["accepted"] == 1

def test_https_independent_catalog_adapter(target):
    data = envelope("catalog_json", json.dumps({"items": [{"sku": "external", "title": "External",
                    "description": "Partner catalog", "category": "snacks", "price": "8.00"}]}))
    with httpx.Client(transport=httpx.MockTransport(lambda request: httpx.Response(200, json=data.model_dump()))) as client:
        assert sync_catalog(target, "https://partner.example/catalog", KEYS, client)["accepted"] == 1
    with pytest.raises(ValueError):
        sync_catalog(target, "http://partner.example/catalog", KEYS)

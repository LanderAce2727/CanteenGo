"""Cross-service, concurrency, rollback and boundary tests, all on temporary databases."""
from concurrent.futures import ThreadPoolExecutor
from datetime import date
import importlib.util
import json
from pathlib import Path
import sqlite3
import time
import httpx
import pytest
from fastapi.testclient import TestClient
from test_technical import target, client, auth, ready, pin, collect, food, envelope, KEY, KEYS
from canteengo.database import connect
from canteengo.imports import process, ImportFailure
from canteengo.automation import sync_catalog, daily_summary, process_folder
from canteengo.migrations import require_schema
from canteengo.automation import folder_lock, write_summary, run_once

def test_folder_exclusive_lock_and_recovery(target, tmp_path):
    inbox = tmp_path / "locked-inbox"
    inbox.mkdir()
    with folder_lock(inbox):
        with pytest.raises(OSError):
            process_folder(target, inbox, KEYS)
    process_folder(target, inbox, KEYS)

def test_daily_files_generated_in_three_formats(target, tmp_path):
    write_summary(target, tmp_path, date(2026, 12, 1))
    for format in ("json", "csv", "xml"):
        assert (tmp_path / f"daily-2026-12-01.{format}").is_file()

def test_retry_limit_persists(target):
    def fail():
        raise ValueError("test failure")
    for now in (100, 200, 400):
        assert not run_once(target, "max-retry", fail, now=now)
    assert not run_once(target, "max-retry", lambda: None, now=1000)
    with connect(target) as db:
        assert db.execute("SELECT attempts FROM job_runs WHERE job_key='max-retry'").fetchone()["attempts"] == 3

def test_sandbox_refuses_database_url():
    from canteengo.sandbox import local_path
    with pytest.raises(ValueError):
        local_path("postgresql://example/database")
    with pytest.raises(ValueError):
        local_path("production.sqlite3")


def test_provider_to_backend_without_menu_overwrite(target):
    provider_path = Path(__file__).resolve().parents[2] / "menu_provider" / "provider.py"
    spec = importlib.util.spec_from_file_location("independent_provider", provider_path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    before = food(target)
    with TestClient(module.create_app(signing_key=KEY)) as provider:
        first = provider.get("/catalog")
        second = provider.get("/catalog")
        assert first.status_code == 200 and first.json()["nonce"] != second.json()["nonce"]
        assert provider.get("/health").json()["status"] == "ok"
    with httpx.Client(transport=httpx.MockTransport(lambda request: httpx.Response(200, json=first.json()))) as upstream:
        result = sync_catalog(target, "https://catalog.example/catalog",
                              {("campus_catalog", "catalog_json"): KEY}, upstream)
    assert result["accepted"] == 8
    assert food(target) == before
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM external_catalog").fetchone()["n"] == 8

def test_catalog_conflicting_price_never_changes_menu(target):
    before = food(target)
    payload = json.dumps({"items": [{"sku": before["id"], "title": "Partner Name",
            "description": "Separate catalog", "category": "meals", "price": "1.00"}]})
    process(target, envelope("catalog_json", payload), KEYS)
    assert food(target) == before

def test_concurrent_collection_exactly_once(client, target):
    number = ready(client, target)
    value = pin(client, number)
    with ThreadPoolExecutor(max_workers=2) as pool:
        results = list(pool.map(lambda _: collect(client, number, value).status_code, range(2)))
    assert sorted(results) == [200, 409]
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM audit WHERE action='CASH_PAID_AND_COLLECTED'").fetchone()["n"] == 1

def test_concurrent_last_stock_import(client, target):
    item = food(target)
    with connect(target) as db:
        db.execute("UPDATE foods SET stock=1 WHERE id=?", (item["id"],))
    def sale(identifier):
        xml = f'<sales><sale id="{identifier}"><sku>{item["id"]}</sku><quantity>1</quantity><unit_price>1</unit_price><sold_at>2026-12-01T12:00:00Z</sold_at></sale></sales>'
        return process(target, envelope("counter_xml", xml), KEYS)
    with ThreadPoolExecutor(max_workers=2) as pool:
        results = list(pool.map(sale, ("one", "two")))
    assert sum(row["accepted"] for row in results) == 1
    assert sum(row["rejected"] for row in results) == 1
    assert food(target)["stock"] == 0

def test_database_failure_rolls_back_whole_batch(target):
    item = food(target)
    with connect(target) as db:
        db.execute("CREATE TRIGGER test_failure BEFORE INSERT ON external_records "
                   "BEGIN SELECT RAISE(ABORT,'test injected failure'); END")
    with pytest.raises(sqlite3.IntegrityError):
        process(target, envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2"), KEYS)
    assert food(target) == item
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM import_runs").fetchone()["n"] == 0

def test_pin_rotation_invalidates_previous(client, target):
    number = ready(client, target)
    previous = pin(client, number)
    with connect(target) as db:
        db.execute("UPDATE pickup_codes SET issued_at=issued_at-61")
    replacement = pin(client, number)
    # Random replacement could equal the previous value; hash rotation still replaces the old credential.
    assert len(replacement) == 6
    if previous != replacement:
        assert collect(client, number, previous).status_code == 400
    assert collect(client, number, replacement).status_code == 200

def test_no_pin_before_ready(client, target):
    assert client.post("/api/orders/CG-UNKNOWN/pickup-pin", headers=auth()).status_code == 404
    number = ready(client, target)
    with connect(target) as db:
        db.execute("UPDATE orders SET status='PREPARING' WHERE number=?", (number,))
    assert client.post(f"/api/orders/{number}/pickup-pin", headers=auth()).status_code == 409

@pytest.mark.parametrize("value", ["", "12345", "1234567", "abcdef", 123456])
def test_invalid_pin_schema(client, target, value):
    number = ready(client, target)
    assert collect(client, number, value).status_code == 422

def test_paid_summary_excludes_uncollected(client, target):
    number = ready(client, target)
    day = date.fromisoformat(time.strftime("%Y-%m-%d", time.gmtime(time.time() + 8 * 3600)))
    assert daily_summary(target, day)["mobile_orders"] == 0
    collect(client, number, pin(client, number))
    assert daily_summary(target, day)["mobile_orders"] == 1

def test_upload_size_limit(client):
    assert client.post("/api/imports", headers=auth(3), content=b"x" * 1500001).status_code == 413

def test_replay_security_event(target):
    item = food(target)
    data = envelope("supplier_csv", f"delivery_id,sku,servings\na,{item['id']},2")
    process(target, data, KEYS)
    with pytest.raises(ImportFailure):
        process(target, data, KEYS)
    with connect(target) as db:
        assert db.execute("SELECT reason FROM import_events").fetchone()["reason"] == "Replay rejected"

def test_report_and_history_role_enforcement(client):
    for route in ("/api/imports", "/api/import-events", "/api/catalog/external", "/api/automation",
                  "/api/reports/daily?day=2026-12-01&format=xml"):
        assert client.get(route, headers=auth(2)).status_code == 403
        assert client.get(route).status_code == 401
        assert client.get(route, headers=auth(3)).status_code == 200

def test_catalog_network_failure_explicit(target):
    def fail(request):
        raise httpx.ConnectError("unavailable")
    with httpx.Client(transport=httpx.MockTransport(fail)) as upstream:
        with pytest.raises(httpx.ConnectError):
            sync_catalog(target, "https://catalog.example/catalog", KEYS, upstream)

def test_signed_catalog_bad_price_rejected(target):
    item = food(target)
    payload = json.dumps({"items": [{"sku": item["id"], "title": "Test", "description": "Test",
                                   "category": "meals", "price": "1.001"}]})
    assert process(target, envelope("catalog_json", payload), KEYS)["rejected"] == 1
    assert food(target) == item

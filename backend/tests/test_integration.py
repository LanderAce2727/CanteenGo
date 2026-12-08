"""Tests for signed imports, CSV/XML adapters, JSON student sync, and daily summaries."""
import json
import time
import httpx
import pytest

@pytest.fixture(autouse=True)
def integration_key(monkeypatch):
    monkeypatch.setenv("CANTEENGO_HMAC_SECRET", "synthetic-only-integration-key-32-bytes")
from canteengo.database import initialize, connect
from canteengo.integration import (
    compute_sha256,
    sign_manifest,
    process_signed_import,
    run_drop_folder_pipeline,
    generate_daily_summary,
    sync_student_directory_api,
)


def make_manifest(manifest_id: str, filename: str, source_type: str, raw: bytes) -> dict:
    fhash = compute_sha256(raw)
    ts = int(time.time())
    return {
        "manifest_id": manifest_id,
        "source_file": filename,
        "source_type": source_type,
        "file_hash": fhash,
        "timestamp": ts,
        "signature": sign_manifest(manifest_id, filename, source_type, fhash, ts),
    }


def test_csv_inventory_import_and_replay_rejection(tmp_path):
    db_path = str(tmp_path / "test.sqlite3")
    initialize(db_path)

    with connect(db_path) as db:
        first_food = db.execute("SELECT id, stock FROM foods LIMIT 1").fetchone()
    food_id, old_stock = first_food["id"], first_food["stock"]

    csv_bytes = f"item_code,restock_qty\n{food_id},10\nINVALID_ID,5\n".encode("utf-8")
    manifest = make_manifest("MAN-CSV-001", "restock.csv", "csv_inventory", csv_bytes)

    res = process_signed_import(db_path, manifest, csv_bytes)
    assert res["status"] == "PARTIAL"
    assert res["accepted"] == 1
    assert res["rejected"] == 1

    with connect(db_path) as db:
        new_stock = db.execute("SELECT stock FROM foods WHERE id=?", (food_id,)).fetchone()["stock"]
        assert new_stock == old_stock + 10

    replay = process_signed_import(db_path, manifest, csv_bytes)
    assert replay["status"] == "REJECTED_REPLAY"


def test_tampered_payload_rejected(tmp_path):
    db_path = str(tmp_path / "test.sqlite3")
    initialize(db_path)

    original = b"item_code,restock_qty\nF1,5\n"
    tampered = b"item_code,restock_qty\nF1,9999\n"
    manifest = make_manifest("MAN-TAMPER-001", "restock.csv", "csv_inventory", original)

    res = process_signed_import(db_path, manifest, tampered)
    assert res["status"] == "REJECTED_SECURITY"


def test_xml_catalog_drop_folder_and_daily_summary(tmp_path):
    db_path = str(tmp_path / "test.sqlite3")
    initialize(db_path)
    drop_dir = tmp_path / "drop_folder"
    drop_dir.mkdir()

    xml_bytes = (
        '<catalog>'
        '<item id="XML01" name="Buko Juice" category="Drinks" price_pesos="25.00" stock="3" emoji="🥥"/>'
        '<item id="XML02" name="Bad Cat" category="Forbidden" price_pesos="10.00" stock="5"/>'
        '</catalog>'
    ).encode("utf-8")
    xml_file = drop_dir / "catalog.xml"
    xml_file.write_bytes(xml_bytes)
    manifest = make_manifest("MAN-XML-001", "catalog.xml", "xml_catalog", xml_bytes)
    (drop_dir / "catalog.manifest.json").write_text(json.dumps(manifest), encoding="utf-8")

    results = run_drop_folder_pipeline(db_path, drop_dir)
    assert len(results) == 1
    assert results[0]["accepted"] == 1
    assert results[0]["rejected"] == 1
    assert not xml_file.exists()
    assert len(list((drop_dir / "archive").glob("*_catalog.xml"))) == 1

    summary = generate_daily_summary(db_path)
    assert summary["total_imports"] == 1
    assert summary["total_rejections"] == 1
    assert any(item["id"] == "xml01" for item in summary["low_stock_items"])


def test_student_directory_json_api_sync(tmp_path):
    db_path = str(tmp_path / "test.sqlite3")
    initialize(db_path)

    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={
            "students": [
                {"student_id": "2024-00123", "role": "undergraduate", "status": "active"},
                {"student_id": "2024-00999", "role": "student", "status": "inactive"},
                {"student_id": "BAD-ID", "role": "admin", "status": "active"},
            ]
        })

    transport = httpx.MockTransport(handler)
    res = sync_student_directory_api(db_path, "https://dnsc.local", transport=transport)
    assert res["status"] == "PARTIAL"
    assert res["accepted"] == 1
    assert res["rejected"] == 2

    with connect(db_path) as db:
        user = db.execute("SELECT username, role FROM users WHERE username='2024-00123'").fetchone()
        assert user is not None
        assert user["role"] == "student"

"""Regression cases for combining the API branch with secure imports/pickup."""
import json
import time
from pathlib import Path
import httpx
import pytest
from test_technical import target, client, auth
from canteengo.database import connect
from canteengo.integration import (compute_sha256, sign_manifest, process_signed_import,
                                  run_drop_folder_pipeline, sync_student_directory_api, verify_manifest)

@pytest.fixture
def key(monkeypatch):
    monkeypatch.setenv("CANTEENGO_HMAC_SECRET", "synthetic-merge-test-signing-key-32bytes")

def manifest(raw, key, *, identifier="MERGE-001", kind="csv_inventory", filename="stock.csv", timestamp=None):
    timestamp = int(time.time()) if timestamp is None else timestamp
    digest = compute_sha256(raw)
    return {"manifest_id": identifier, "source_file": filename, "source_type": kind,
            "file_hash": digest, "timestamp": timestamp,
            "signature": sign_manifest(identifier, filename, kind, digest, timestamp)}

def test_legacy_key_has_no_default(monkeypatch):
    monkeypatch.delenv("CANTEENGO_HMAC_SECRET", raising=False)
    with pytest.raises(ValueError):
        sign_manifest("id", "file", "kind", "digest", 1)

@pytest.mark.parametrize("offset", [-1000, 1000])
def test_legacy_timestamp_rejected(target, key, offset):
    raw = b"item_code,restock_qty\nchicken,1"
    data = manifest(raw, key, timestamp=int(time.time()) + offset)
    assert process_signed_import(target, data, raw)["status"] == "REJECTED_SECURITY"

def test_legacy_digest_replay_with_new_id(target, key):
    raw = b"item_code,restock_qty\nchicken,1"
    assert process_signed_import(target, manifest(raw, key), raw)["accepted"] == 1
    assert process_signed_import(target, manifest(raw, key, identifier="MERGE-002"), raw)["status"] == "REJECTED_REPLAY"

def test_legacy_cannot_overwrite_existing_food(target, key):
    raw = b'<catalog><item id="chicken" name="Changed" category="Meals" price_pesos="1" stock="9999"/></catalog>'
    with connect(target) as db:
        before = dict(db.execute("SELECT * FROM foods WHERE id='chicken'").fetchone())
    assert process_signed_import(target, manifest(raw, key, kind="xml_catalog", filename="catalog.xml"), raw)["rejected"] == 1
    with connect(target) as db:
        assert dict(db.execute("SELECT * FROM foods WHERE id='chicken'").fetchone()) == before

def test_legacy_stock_limit(target, key):
    raw = b"item_code,restock_qty\nchicken,10000"
    assert process_signed_import(target, manifest(raw, key), raw)["rejected"] == 1

def test_legacy_xml_entity_forbidden(target, key):
    raw = b'<!DOCTYPE catalog [<!ENTITY x "expanded">]><catalog><item name="&x;"/></catalog>'
    assert process_signed_import(target, manifest(raw, key, kind="xml_catalog", filename="catalog.xml"), raw)["status"] == "FAILED_VALIDATION"

def test_legacy_path_traversal_never_reads_outside(target, key, tmp_path):
    inbox = tmp_path / "drop"
    inbox.mkdir()
    outside = tmp_path / "outside.csv"
    raw = b"item_code,restock_qty\nchicken,2"
    outside.write_bytes(raw)
    (inbox / "test.manifest.json").write_text(json.dumps(manifest(raw, key, filename="../outside.csv")))
    result = run_drop_folder_pipeline(target, inbox)
    assert result[0]["status"] == "REJECTED_SECURITY" and outside.read_bytes() == raw

def test_directory_cannot_grant_privileged_roles(target):
    payload = {"students": [
        {"student_id": "2026-00123", "role": "admin", "status": "active"},
        {"student_id": "2026-00124", "role": "student", "status": "active"}]}
    result = sync_student_directory_api(target, "https://directory.example/students",
        transport=httpx.MockTransport(lambda request: httpx.Response(200, json=payload)))
    assert result["accepted"] == result["rejected"] == 1
    with connect(target) as db:
        assert db.execute("SELECT 1 FROM users WHERE username='2026-00123'").fetchone() is None
        assert not db.execute("SELECT raw_record FROM rejection_logs").fetchone()["raw_record"]

def google(monkeypatch, claims):
    monkeypatch.setenv("GOOGLE_WEB_CLIENT_ID", "test-web")
    def fake_get(self, url, params=None):
        return httpx.Response(200, request=httpx.Request("GET", url), json=claims)
    monkeypatch.setattr(httpx.Client, "get", fake_get)

@pytest.mark.parametrize("change", [{"aud": "wrong"}, {"iss": "wrong"}, {"email_verified": False}, {"sub": None}])
def test_google_invalid_claims_rejected(client, monkeypatch, change):
    claims = {"aud": "test-web", "iss": "https://accounts.google.com", "sub": "google-test",
              "email_verified": True, "exp": int(time.time()) + 300}
    google(monkeypatch, claims | change)
    assert client.post("/api/auth/google", json={"id_token": "x" * 30}).status_code == 401

def test_google_provider_rejects_invalid_or_expired_token(client, monkeypatch):
    monkeypatch.setenv("GOOGLE_WEB_CLIENT_ID", "test-web")
    monkeypatch.setattr(httpx.Client, "get", lambda self, url, params=None:
        httpx.Response(400, request=httpx.Request("GET", url), json={"error": "invalid_token"}))
    assert client.post("/api/auth/google", json={"id_token": "x" * 30}).status_code == 401

def test_friend_google_link_preserves_account_role(client, target, monkeypatch):
    with connect(target) as db:
        db.execute("UPDATE users SET google_sub='linked-admin' WHERE role='admin'")
    google(monkeypatch, {"aud": "test-web", "iss": "https://accounts.google.com", "sub": "linked-admin",
                         "email_verified": True, "exp": int(time.time()) + 300})
    # Restored friend API preserves linked account roles; the customer UI rejects privileged roles.
    assert client.post("/api/auth/google", json={"id_token": "x" * 30}).json()["role"] == "admin"
    assert client.post("/api/auth/google", json={"id_token": "x" * 30, "portal": "admin"}).status_code == 200

def test_friend_google_email_link_compatibility(client, target, monkeypatch):
    with connect(target) as db:
        db.execute("UPDATE users SET google_email='boss@example.com' WHERE role='admin'")
    google(monkeypatch, {"aud": "test-web", "iss": "https://accounts.google.com", "sub": "external-email",
                         "email": "boss@example.com", "email_verified": True, "exp": int(time.time()) + 300})
    assert client.post("/api/auth/google", json={"id_token": "x" * 30, "portal": "admin"}).json()["role"] == "admin"

def test_sold_out_inventory_visible_only_to_staff(client, target):
    with connect(target) as db:
        db.execute("UPDATE foods SET stock=0 WHERE id='chicken'")
    assert "chicken" not in {row["id"] for row in client.get("/api/menu", headers=auth()).json()}
    assert "chicken" in {row["id"] for row in client.get("/api/menu", headers=auth(3)).json()}

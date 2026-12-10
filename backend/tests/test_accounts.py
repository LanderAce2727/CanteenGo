"""Account workflows use synthetic users and isolated temporary SQLite only."""
import time
from uuid import uuid4
import httpx
import pytest
from fastapi.testclient import TestClient
from test_technical import target, auth, KEYS, ready, pin, collect
from test_stalls import register, place
from canteengo.app import create_app
from canteengo.database import connect
from canteengo.stalls import migrate_stalls
from canteengo.account_migration import migrate_accounts
from canteengo.security import token_hash

@pytest.fixture
def api(target):
    migrate_stalls(target)
    migrate_accounts(target)
    with TestClient(create_app(target, technical_features=True, stalls_enabled=True,
                               account_features=True, import_keys=KEYS)) as api:
        yield api

def staff_body():
    return {"username": "kitchen1", "password": "kitchen123", "name": "Kitchen One",
            "email": "staff@example.test", "job_title": "Kitchen Staff"}

def grant_url(stall):
    return f"/api/stalls/{stall['id']}/members"

def test_profile_roundtrip_own_account_only(api):
    value = {"display_name": "Customer Name", "student_id": "2026-12",
             "contact_email": "contact@example.test", "phone": "+63 900 123"}
    assert api.patch("/api/profile", headers=auth(), json=value).status_code == 200
    profile = api.get("/api/profile", headers=auth()).json()
    assert profile["display_name"] == value["display_name"] and profile["google_email"] == ""
    assert api.get("/api/profile", headers=auth(4)).json()["display_name"] == "user4"
    assert api.patch("/api/profile", headers=auth(), json=value | {"user_id": 4}).status_code == 422

@pytest.mark.parametrize("user", [2, 3])
def test_noncustomers_cannot_edit_customer_profile(api, user):
    assert api.get("/api/profile", headers=auth(user)).status_code == 403

def test_profile_rejects_invalid_contact_email(api):
    assert api.patch("/api/profile", headers=auth(),
                     json={"display_name": "Test", "contact_email": "not email"}).status_code == 422

def test_order_status_notifications_and_persistent_reads(api, target):
    number = ready(api, target)
    rows = api.get("/api/notifications", headers=auth()).json()
    notice = next(n for n in rows if n["number"] == number)
    assert notice["status"] == "READY" and notice["unread"] and notice["created_at"]
    assert api.get("/api/notifications", headers=auth(4)).json() == []
    assert api.post(f"/api/notifications/{number}/read", headers=auth(),
                    json={"status": "READY"}).status_code == 204
    assert not api.get("/api/notifications", headers=auth()).json()[0]["unread"]
    assert collect(api, number, pin(api, number)).status_code == 200
    latest = api.get("/api/notifications", headers=auth()).json()[0]
    assert latest["status"] == "COMPLETED" and latest["unread"]
    assert api.post("/api/notifications/read-all", headers=auth()).status_code == 204
    assert not api.get("/api/notifications", headers=auth()).json()[0]["unread"]

def test_notification_read_rejects_foreign_order(api, target):
    number = ready(api, target)
    assert api.post(f"/api/notifications/{number}/read", headers=auth(4),
                    json={"status": "READY"}).status_code == 404

def test_admin_creates_real_staff_and_staff_has_no_admin_access(api):
    response = api.post("/api/admin/staff", headers=auth(3), json=staff_body())
    assert response.status_code == 201
    token = api.post("/api/auth/login", json={"username": "kitchen1", "password": "kitchen123"}).json()
    assert token["role"] == "staff"
    headers = {"Authorization": "Bearer " + token["access_token"]}
    assert api.get("/api/orders", headers=headers).status_code == 200
    assert api.get("/api/admin/staff", headers=headers).status_code == 403
    assert api.get("/api/reports/orders", headers=headers).status_code == 403
    assert "kitchen1" in {s["username"] for s in api.get("/api/admin/staff", headers=auth(3)).json()}

@pytest.mark.parametrize("user", [1, 2, 4])
def test_only_admin_can_create_staff(api, user):
    assert api.post("/api/admin/staff", headers=auth(user), json=staff_body()).status_code == 403

def test_staff_creation_cannot_create_admin_or_weak_password(api):
    assert api.post("/api/admin/staff", headers=auth(3),
                    json=staff_body() | {"role": "admin"}).status_code == 422
    assert api.post("/api/admin/staff", headers=auth(3),
                    json=staff_body() | {"password": "short"}).status_code == 422

def test_disable_and_remove_staff_revoke_sessions(api):
    identifier = api.post("/api/admin/staff", headers=auth(3), json=staff_body()).json()["id"]
    token = api.post("/api/auth/login", json={"username": "kitchen1", "password": "kitchen123"}).json()["access_token"]
    details = {"name": "Kitchen One", "active": False}
    assert api.patch(f"/api/admin/staff/{identifier}", headers=auth(3), json=details).status_code == 200
    assert api.get("/api/auth/me", headers={"Authorization": "Bearer " + token}).status_code == 401
    assert api.post("/api/auth/login", json={"username": "kitchen1", "password": "kitchen123"}).status_code == 403
    assert api.delete(f"/api/admin/staff/{identifier}", headers=auth(3)).status_code == 204
    assert identifier not in {s["id"] for s in api.get("/api/admin/staff", headers=auth(3)).json()}

def test_archive_rejects_active_orders_and_nonadmin(api, target):
    number = ready(api, target)
    assert api.delete(f"/api/admin/orders/{number}", headers=auth(3)).status_code == 409
    assert api.delete(f"/api/admin/orders/{number}", headers=auth(2)).status_code == 403

def test_archive_keeps_customer_history_payment_and_sales(api, target):
    number = ready(api, target)
    assert collect(api, number, pin(api, number)).status_code == 200
    assert api.delete(f"/api/admin/orders/{number}", headers=auth(3)).status_code == 204
    assert number not in {o["number"] for o in api.get("/api/orders", headers=auth(3)).json()}
    assert number in {o["number"] for o in api.get("/api/orders", headers=auth()).json()}
    assert number in {o["number"] for o in api.get("/api/reports/orders", headers=auth(3)).json()}
    assert number in {o["number"] for o in api.get("/api/admin/report-orders", headers=auth(3)).json()}
    with connect(target) as db:
        assert db.execute("SELECT paid_at FROM pickup_codes WHERE order_number=?", (number,)).fetchone()["paid_at"]

def test_owner_grants_and_revokes_management_without_role_escalation(api, target):
    stall, items = register(api)
    url = grant_url(stall)
    assert api.post(url, headers=auth(), json={"account": "user4"}).status_code == 201
    assert api.get("/api/stalls", headers=auth(4)).json()[0]["can_manage"]
    assert not api.get("/api/stalls", headers=auth(4)).json()[0]["is_owner"]
    assert api.patch(f"/api/stalls/{stall['id']}/menu/{items[0]['id']}", headers=auth(4),
                     json={"name": "Updated meal", "price_centavos": 6500, "stock": 5}).status_code == 200
    assert api.delete(url + "/4", headers=auth()).status_code == 204
    assert api.get(f"/api/stalls/{stall['id']}/orders", headers=auth(4)).status_code == 404
    assert not api.get("/api/stalls", headers=auth(4)).json()[0]["can_manage"]
    with connect(target) as db:
        assert db.execute("SELECT role FROM users WHERE id=4").fetchone()["role"] == "student"

def test_delegates_cannot_grant_access_or_manage_other_stalls(api):
    first, _ = register(api)
    other, _ = register(api, 4, "Other")
    assert api.post(grant_url(first), headers=auth(), json={"account": "user4"}).status_code == 201
    assert api.post(grant_url(first), headers=auth(4), json={"account": "user2"}).status_code == 403
    assert api.get(f"/api/stalls/{other['id']}/orders", headers=auth()).status_code == 404

def test_admin_has_no_implicit_stall_management(api):
    stall, items = register(api)
    assert api.get(f"/api/stalls/{stall['id']}/orders", headers=auth(3)).status_code == 404
    assert api.post(grant_url(stall), headers=auth(3), json={"account": "user4"}).status_code == 403
    assert api.patch(f"/api/menu/{items[0]['id']}/stock", headers=auth(3), json={"stock": 10}).status_code == 403

def test_contact_email_cannot_be_used_as_verified_google_identity(api):
    stall, _ = register(api)
    api.patch("/api/profile", headers=auth(4),
              json={"display_name": "Test", "contact_email": "unverified@example.test"})
    assert api.post(grant_url(stall), headers=auth(), json={"account": "unverified@example.test"}).status_code == 404

def test_verified_google_email_resolves_customer_and_keeps_profile(api, monkeypatch):
    stall, _ = register(api)
    monkeypatch.setenv("GOOGLE_WEB_CLIENT_ID", "test-web")
    claims = {"aud": "test-web", "iss": "accounts.google.com", "sub": "unique-google-customer",
              "email_verified": "true", "email": "google@example.test", "name": "Google Customer"}
    monkeypatch.setattr(httpx.Client, "get", lambda self, url, params=None:
                        httpx.Response(200, request=httpx.Request("GET", url), json=claims))
    login = api.post("/api/auth/google", json={"id_token": "x" * 30}).json()
    headers = {"Authorization": "Bearer " + login["access_token"]}
    profile = api.request("GET", "/api/profile", headers=headers).json()
    assert profile["google_email"] == "google@example.test" and profile["display_name"] == "Google Customer"
    assert api.post(grant_url(stall), headers=auth(), json={"account": "GOOGLE@example.test"}).status_code == 201

def test_delegate_can_prepare_and_collect_only_granted_stall(api):
    stall, items = register(api)
    api.post(grant_url(stall), headers=auth(), json={"account": "user4"})
    number = place(api, items[0], user=1).json()["number"]
    for status in ("PREPARING", "READY"):
        assert api.patch(f"/api/orders/{number}/status", headers=auth(4), json={"status": status}).status_code == 200
    code = api.post(f"/api/orders/{number}/pickup-pin", headers=auth()).json()["pin"]
    assert api.post(f"/api/orders/{number}/collect", headers=auth(4),
                    json={"pin": code, "cash_confirmed": True}).status_code == 200

def test_cannot_mark_future_notification_read(api):
    number = place(api, {"id": "chicken"}, user=1).json()["number"]
    assert api.post(f"/api/notifications/{number}/read", headers=auth(),
                    json={"status": "READY"}).status_code == 409
    assert api.get("/api/notifications", headers=auth()).json()[0]["unread"]


def test_removed_staff_stays_disabled_if_optional_account_pages_disabled(api, target):
    identifier = api.post("/api/admin/staff", headers=auth(3), json=staff_body()).json()["id"]
    api.delete(f"/api/admin/staff/{identifier}", headers=auth(3))
    with TestClient(create_app(target, technical_features=True, stalls_enabled=True,
                               account_features=False, import_keys=KEYS)) as legacy_pages:
        assert legacy_pages.post("/api/auth/login", json={"username": "kitchen1", "password": "kitchen123"}).status_code == 403


def test_concurrent_first_google_login_keeps_one_customer(api, target, monkeypatch):
    from concurrent.futures import ThreadPoolExecutor
    monkeypatch.setenv("GOOGLE_WEB_CLIENT_ID", "test-web")
    claims = {"aud": "test-web", "iss": "accounts.google.com", "sub": "concurrent-google-customer",
              "email_verified": "true", "email": "concurrent@example.test", "name": "Concurrent Customer"}
    monkeypatch.setattr(httpx.Client, "get", lambda self, url, params=None:
                        httpx.Response(200, request=httpx.Request("GET", url), json=claims))
    with ThreadPoolExecutor(max_workers=2) as pool:
        responses = list(pool.map(lambda _: api.post("/api/auth/google", json={"id_token": "x" * 30}), range(2)))
    assert [r.status_code for r in responses] == [200, 200]
    assert responses[0].json()["username"] == responses[1].json()["username"]
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM users WHERE google_sub=?", (claims["sub"],)).fetchone()["n"] == 1


@pytest.mark.parametrize("url", ["/api/profile", "/api/notifications", "/api/admin/staff"])
def test_new_account_routes_require_sign_in(api, url):
    assert api.get(url).status_code == 401


def test_profile_patch_preserves_unspecified_details(api):
    api.patch("/api/profile", headers=auth(), json={"display_name": "Original",
        "contact_email": "contact@example.test", "phone": "+63 900", "student_id": "2026-123"})
    value = api.patch("/api/profile", headers=auth(), json={"display_name": "Updated"}).json()
    assert value["phone"] == "+63 900" and value["contact_email"] == "contact@example.test"
    assert value["student_id"] == "2026-123" and value["display_name"] == "Updated"


@pytest.mark.parametrize("image", ["not an image", "PHN2Zz5iYWQ8L3N2Zz4=", "x" * 45001])
def test_profile_rejects_invalid_picture_without_mutation(api, target, image):
    assert api.patch("/api/profile", headers=auth(), json={"display_name": "Photo", "photo_base64": image}).status_code == 422
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM customer_profile_images").fetchone()["n"] == 0


def test_migration_three_is_idempotent(api, target):
    api.patch("/api/profile", headers=auth(), json={"display_name": "Preserved"})
    migrate_accounts(target)
    assert api.get("/api/profile", headers=auth()).json()["display_name"] == "Preserved"

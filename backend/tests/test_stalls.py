"""Real Tabuan ownership, checkout, pickup and Google-history tests on isolated SQLite."""
from uuid import uuid4
import time
import httpx
import pytest
from fastapi.testclient import TestClient
from test_technical import target, auth, KEYS
from canteengo.app import create_app
from canteengo.database import connect
from canteengo.stalls import migrate_stalls, valid_image

@pytest.fixture
def api(target):
    migrate_stalls(target)
    with TestClient(create_app(target, technical_features=True, stalls_enabled=True, import_keys=KEYS)) as client:
        yield client

def register(api, user=1, name="My stall", menu=True):
    body = {"name": name, "description": "Campus seller", "menu": [
        {"name": "Rice meal", "description": "Lunch", "category": "Meals", "price_centavos": 6500, "stock": 5}
    ] if menu else []}
    response = api.post("/api/stalls", headers=auth(user), json=body)
    assert response.status_code == 201, response.text
    stall = response.json()
    items = api.get(f"/api/stalls/{stall['id']}/menu", headers=auth(user)).json()
    return stall, items

def place(api, food, user=4):
    return api.post("/api/orders", headers=auth(user), json={
        "customer": "Customer", "request_id": str(uuid4()), "items": [{"food_id": food["id"], "quantity": 1}]})

def test_no_default_stalls(api):
    assert api.get("/api/stalls", headers=auth()).json() == []

def test_register_persists_ownership_and_menu(api, target):
    stall, items = register(api)
    assert stall["is_owner"] and len(items) == 1
    assert items[0]["stall_id"] == stall["id"]
    with connect(target) as db:
        assert db.execute("SELECT role FROM users WHERE id=1").fetchone()["role"] == "student"
    assert api.get("/api/stalls", headers=auth(4)).json()[0]["is_owner"] is False

def test_owner_only_one_stall(api):
    register(api)
    assert api.post("/api/stalls", headers=auth(), json={"name": "Second", "menu": []}).status_code == 409

def test_registration_atomic_bad_menu(api):
    response = api.post("/api/stalls", headers=auth(), json={"name": "Invalid",
        "menu": [{"name": "Food", "price_centavos": -1, "stock": 1}]})
    assert response.status_code == 422
    assert api.get("/api/stalls", headers=auth()).json() == []

def test_authentication_required(api):
    assert api.get("/api/stalls").status_code == 401
    assert api.post("/api/stalls", json={"name": "No auth"}).status_code == 401

def test_only_customers_register_stalls(api):
    assert api.post("/api/stalls", headers=auth(2), json={"name": "Staff"}).status_code == 403

def test_menu_is_filtered_by_selected_stall(api):
    first, first_menu = register(api)
    second, second_menu = register(api, 4, "Another stall")
    assert {x["id"] for x in api.get(f"/api/stalls/{first['id']}/menu", headers=auth(4)).json()} == {first_menu[0]["id"]}
    assert second_menu[0]["id"] not in {x["id"] for x in api.get("/api/menu", headers=auth()).json()}

def test_owner_can_add_and_edit_menu(api):
    stall, _ = register(api, menu=False)
    url = f"/api/stalls/{stall['id']}/menu"
    body = {"name": "Drink", "price_centavos": 2000, "stock": 10}
    added = api.post(url, headers=auth(), json=body)
    assert added.status_code == 201
    updated = api.patch(url + "/" + added.json()["id"], headers=auth(), json=body | {"stock": 0})
    assert updated.status_code == 200
    assert api.get(url, headers=auth(4)).json() == []
    assert api.get(url, headers=auth()).json()[0]["stock"] == 0

def test_nonowner_cannot_edit_profile_or_menu(api):
    stall, items = register(api)
    url = f"/api/stalls/{stall['id']}"
    assert api.patch(url, headers=auth(4), json={"name": "Hijacked"}).status_code == 404
    assert api.post(url + "/menu", headers=auth(4), json={"name": "Bad", "price_centavos": 1}).status_code == 404
    assert api.patch(url + "/menu/" + items[0]["id"], headers=auth(4),
                     json={"name": "Bad", "price_centavos": 1}).status_code == 404

def test_cannot_edit_another_stalls_item(api):
    first, items = register(api)
    second, _ = register(api, 4, "Other")
    assert api.patch(f"/api/stalls/{second['id']}/menu/{items[0]['id']}", headers=auth(4),
                     json={"name": "Bad", "price_centavos": 1}).status_code == 404

def test_closed_stall_cannot_receive_new_orders(api):
    stall, items = register(api)
    assert api.patch(f"/api/stalls/{stall['id']}", headers=auth(),
                     json={"name": stall["name"], "active": False}).status_code == 200
    assert api.get("/api/stalls", headers=auth(4)).json() == []
    assert place(api, items[0]).status_code == 409

def test_reject_mixed_stall_checkout(api):
    _, items = register(api)
    response = api.post("/api/orders", headers=auth(4), json={"customer": "Customer",
        "request_id": str(uuid4()), "items": [{"food_id": items[0]["id"], "quantity": 1},
                                             {"food_id": "chicken", "quantity": 1}]})
    assert response.status_code == 409

def test_owner_order_workflow_and_customer_tracking(api):
    stall, items = register(api)
    order = place(api, items[0])
    assert order.status_code == 201
    number = order.json()["number"]
    seller_url = f"/api/stalls/{stall['id']}/orders"
    assert api.get(seller_url, headers=auth()).json()[0]["number"] == number
    assert api.get(seller_url, headers=auth(4)).status_code == 404
    assert number in {o["number"] for o in api.get("/api/orders", headers=auth(4)).json()}
    assert number not in {o["number"] for o in api.get("/api/orders", headers=auth(2)).json()}
    for status in ("PREPARING", "READY"):
        assert api.patch(f"/api/orders/{number}/status", headers=auth(),
                         json={"status": status}).status_code == 200
    code = api.post(f"/api/orders/{number}/pickup-pin", headers=auth(4)).json()["pin"]
    body = {"pin": code, "cash_confirmed": True}
    assert api.post(f"/api/orders/{number}/collect", headers=auth(2), json=body).status_code == 403
    assert api.post(f"/api/orders/{number}/collect", headers=auth(), json=body).status_code == 200
    assert api.post(f"/api/orders/{number}/collect", headers=auth(), json=body).status_code == 409
    assert api.get("/api/orders", headers=auth(4)).json()[0]["status"] == "COMPLETED"

def test_other_owner_cannot_manage_order(api):
    _, items = register(api)
    register(api, 4, "Other stall")
    number = place(api, items[0], user=1).json()["number"]
    assert api.patch(f"/api/orders/{number}/status", headers=auth(4),
                     json={"status": "PREPARING"}).status_code == 403

def test_customer_cannot_manage_canteen_order(api):
    register(api)
    number = place(api, {"id": "chicken"}, user=4).json()["number"]
    assert api.patch(f"/api/orders/{number}/status", headers=auth(), json={"status": "PREPARING"}).status_code == 403

def test_order_prices_and_inventory_are_server_owned(api):
    _, items = register(api)
    first = place(api, items[0])
    assert first.json()["total_centavos"] == 6500
    for _ in range(4):
        assert place(api, items[0]).status_code == 201
    assert place(api, items[0]).status_code == 409

@pytest.mark.parametrize("payload", ["bad", "PHN2Zz5iYWQ8L3N2Zz4=", ""])
def test_logo_validation(payload):
    if payload:
        with pytest.raises(ValueError):
            valid_image(payload)
    else:
        assert valid_image(payload) == ""

def test_google_customer_returns_same_history_and_stall(api, target, monkeypatch):
    monkeypatch.setenv("GOOGLE_WEB_CLIENT_ID", "web-test")
    claims = {"aud": "web-test", "iss": "https://accounts.google.com", "email_verified": "true",
              "sub": "stable-google-subject", "exp": int(time.time()) + 3600, "name": "Google Full Name"}
    monkeypatch.setattr(httpx.Client, "get", lambda self, url, params=None:
        httpx.Response(200, request=httpx.Request("GET", url), json=claims))
    # Call underlying Client GET normally through TestClient.request because the provider GET is mocked.
    first = api.post("/api/auth/google", json={"id_token": "x" * 30}).json()
    headers = {"Authorization": "Bearer " + first["access_token"]}
    order = api.post("/api/orders", headers=headers, json={"customer": first["display_name"],
        "items": [{"food_id": "chicken", "quantity": 1}], "request_id": str(uuid4())}).json()
    api.post("/api/auth/logout", headers=headers)
    second = api.post("/api/auth/google", json={"id_token": "x" * 30}).json()
    assert first["username"] == second["username"] and second["display_name"] == "Google Full Name"
    history = api.request("GET", "/api/orders", headers={"Authorization": "Bearer " + second["access_token"]}).json()
    assert order["number"] in {row["number"] for row in history}
    with connect(target) as db:
        assert db.execute("SELECT COUNT(*) AS n FROM users WHERE google_sub='stable-google-subject'").fetchone()["n"] == 1

def test_google_requires_server_configuration(api, monkeypatch):
    monkeypatch.delenv("GOOGLE_WEB_CLIENT_ID", raising=False)
    assert api.post("/api/auth/google", json={"id_token": "x" * 30}).status_code == 503

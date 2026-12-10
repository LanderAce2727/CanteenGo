"""CanteenGo REST API. Run from backend with python -m uvicorn canteengo.app:app."""
from contextlib import asynccontextmanager
from datetime import date, timedelta
from typing import Literal
import csv
import io
import json
import os
from pathlib import Path
import secrets
import time
import uuid
from xml.etree.ElementTree import Element, SubElement, tostring

from dotenv import load_dotenv
from fastapi import Depends, FastAPI, HTTPException, Query, Request, Response
from fastapi.responses import HTMLResponse, JSONResponse
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
import httpx

from .database import connect, initialize, database_target, begin_order_write, begin_login_write, INTEGRITY_ERRORS
from .schemas import Credentials, RegistrationCredentials, NewOrder, StatusChange, StockChange, GoogleLogin
from .security import password_hash, password_matches, token_hash

load_dotenv(Path(__file__).resolve().parents[1] / ".env")
BEARER = HTTPBearer(auto_error=False)
SESSION_SECONDS = 8 * 60 * 60
STATUSES = ["PLACED", "PREPARING", "READY", "COMPLETED"]

HOME_PAGE = """<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>CanteenGo</title>
<style>body{font-family:sans-serif;max-width:640px;margin:40px auto;padding:0 20px;
background:#FFF0DC;color:#60391F;line-height:1.6}a{color:#B95319}</style></head><body>
<h1>CanteenGo</h1>
<p>CanteenGo is a campus canteen pre-order app for Davao del Norte State College (DNSC).
Students browse the menu, place an order and pay cash on pickup. Canteen staff prepare
orders and administrators manage stock and reports.</p>
<p>Students may sign in with a username and password or with Google. This is a student
project for IT312 (Integrative Programming and Technologies).</p>
<p><a href="/privacy">Privacy Policy</a></p></body></html>"""

PRIVACY_PAGE = """<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>CanteenGo Privacy Policy</title>
<style>body{font-family:sans-serif;max-width:640px;margin:40px auto;padding:0 20px;
background:#FFF0DC;color:#60391F;line-height:1.6}a{color:#B95319}</style></head><body>
<h1>CanteenGo Privacy Policy</h1>
<p>CanteenGo is a student project of Davao del Norte State College (DNSC).</p>
<h2>What we access from your Google account</h2>
<p>When you choose "Continue with Google", we receive your Google account identifier,
your name and your email address, only to sign you in. Your name is shown inside the
app. We store your Google account identifier and, when account workflows are enabled,
your verified Google email and display name. These identify your account across sign-ins
and allow a stall owner to grant you management access by verified email or username.
We do not read your Gmail, contacts, files or other Google data.</p>
<h2>What else we store</h2>
<p>Your username, a salted password hash (for password accounts), your orders, the pickup
name you enter at checkout, and a log of order and stock actions. If you edit your
profile, we also store the display name, student ID, contact email and phone number you
choose to provide. A typed contact email is not treated as a verified Google identity.
We store notification read status, stall details/photos and explicitly granted stall
management access. Staff contact details and account status are maintained by administrators.</p>
<h2>How we use and share it</h2>
<p>We use this data only to run the canteen ordering service. We do not sell it or share
it with third parties, except the hosting and database providers that run the service.
Canteen staff can see canteen orders; stall owners and their authorized managers can
see orders for their own stall. Administrators can view operational records and reports.
Removing a completed order from the administrator list preserves customer history,
payment records and the audit trail.</p>
<h2>Your choices</h2>
<p>You may stop using the app at any time. To ask for your account to be removed, contact
us at fellroseanquillano090@gmail.com</p>
<p><a href="/">Back to CanteenGo</a></p></body></html>"""


def order_json(row):
    return {
        "number": row["number"], "customer": row["customer"],
        "items": json.loads(row["items"]), "total_centavos": row["total_centavos"],
        "status": row["status"], "created_at": row["created_at"],
    }


def create_app(db_path=None, *, technical_features=None, import_keys=None, stalls_enabled=None, account_features=None):
    enabled = (os.getenv("CANTEENGO_TECHNICAL_FEATURES") == "1") if technical_features is None else technical_features
    stalls_on = (os.getenv("CANTEENGO_STALLS") == "1") if stalls_enabled is None else stalls_enabled
    accounts_on = (os.getenv("CANTEENGO_ACCOUNTS") == "1") if account_features is None else account_features
    if accounts_on and not stalls_on:
        raise ValueError("Account workflows require Tabuan and migrations 001/002/003")
    if stalls_on and not enabled:
        raise ValueError("Tabuan requires secure pickup: enable technical features after migration")
    accounts_present = bool(accounts_on)
    path = database_target(db_path)
    dummy_hash = password_hash(secrets.token_urlsafe(32))

    @asynccontextmanager
    async def lifespan(_app):
        nonlocal accounts_present
        initialize(path)
        if enabled:
            from .migrations import require_schema
            require_schema(path)
            with connect(path) as db:
                accounts_present = bool(db.execute("SELECT 1 FROM technical_migrations WHERE version=?", ("003_accounts_workflows",)).fetchone())
        if stalls_on:
            from .stalls import require_stalls
            require_stalls(path)
        if accounts_on:
            from .account_migration import require_accounts
            require_accounts(path)
        yield

    api = FastAPI(title="CanteenGo API", version="0.1.0", lifespan=lifespan)
    api.state.db_path = path

    @api.middleware("http")
    async def query_allowlist(request: Request, call_next):
        # Bound the actual stream, including chunked uploads with no Content-Length.
        limit = 1500000 if request.url.path == "/api/imports" or request.url.path.startswith("/api/stalls") else 65536
        if request.method in ("POST", "PUT", "PATCH"):
            body = bytearray()
            async for chunk in request.stream():
                body.extend(chunk)
                if len(body) > limit:
                    return JSONResponse(status_code=413, content={"detail": "Request body too large"})
            request._body = bytes(body)
        allowed = {
            "/api/reports/orders": {"format"},
            "/api/operating-days": {"start", "count"},
            "/api/reports/daily": {"day", "format"},
        }.get(request.url.path, set())
        keys = list(request.query_params.keys())
        if request.url.path.startswith("/api/") and (
            set(keys) - allowed or any(len(request.query_params.getlist(k)) > 1 for k in keys)
        ):
            return JSONResponse(status_code=422, content={"detail": "Unknown or duplicate query parameter"})
        response = await call_next(request)
        response.headers["Cache-Control"] = "no-store"
        response.headers["X-Content-Type-Options"] = "nosniff"
        return response

    def current_user(credentials: HTTPAuthorizationCredentials | None = Depends(BEARER)):
        if credentials is None:
            raise HTTPException(401, "Please sign in", headers={"WWW-Authenticate": "Bearer"})
        with connect(path) as db:
            user = db.execute(
                "SELECT u.id,u.username,u.role FROM sessions s JOIN users u ON u.id=s.user_id "
                "WHERE s.token_hash=? AND s.expires_at>?",
                (token_hash(credentials.credentials), int(time.time())),
            ).fetchone()
        if user is None:
            raise HTTPException(401, "Session expired or invalid", headers={"WWW-Authenticate": "Bearer"})
        if accounts_present and user["role"] == "staff":
            with connect(path) as db:
                state = db.execute("SELECT active,deleted FROM staff_accounts WHERE user_id=?", (user["id"],)).fetchone()
                if state and (not state["active"] or state["deleted"]):
                    raise HTTPException(401, "Staff account is inactive")
        return dict(user)

    def staff(user=Depends(current_user)):
        if user["role"] not in ("staff", "admin"):
            raise HTTPException(403, "Staff access required")
        return user

    def admin(user=Depends(current_user)):
        if user["role"] != "admin":
            raise HTTPException(403, "Administrator access required")
        return user

    def authorize_order(db, user, number):
        if stalls_on:
            from .stalls import authorize_operator
            authorize_operator(db, user, number, sharing_enabled=accounts_on)
        elif user["role"] not in ("staff", "admin"):
            raise HTTPException(403, "Staff access required")

    @api.get("/", response_class=HTMLResponse, include_in_schema=False)
    def home_page():
        return HOME_PAGE

    @api.get("/privacy", response_class=HTMLResponse, include_in_schema=False)
    def privacy_page():
        return PRIVACY_PAGE

    @api.get("/api/health")
    def health():
        with connect(path) as db:
            db.execute("SELECT 1")
        return {"status": "ok", "service": "CanteenGo", "secure_pickup": bool(enabled), "tabuan": bool(stalls_on), "accounts": bool(accounts_on)}

    @api.post("/api/auth/register", status_code=201)
    def register(body: RegistrationCredentials):
        # Public registration ALWAYS creates students; roles cannot be supplied by clients.
        encoded = password_hash(body.password)
        try:
            with connect(path) as db:
                db.execute("INSERT INTO users(username,password_hash,role) VALUES (?,?,'student')",
                           (body.username, encoded))
        except INTEGRITY_ERRORS:
            raise HTTPException(409, "Username already registered")
        return {"username": body.username, "role": "student"}

    @api.post("/api/auth/login")
    def login(body: Credentials):
        now = int(time.time())
        with connect(path) as db:
            begin_login_write(db)
            db.execute("DELETE FROM login_attempts WHERE attempted_at<=?", (now - 60,))
            attempts = db.execute("SELECT COUNT(*) AS attempts FROM login_attempts WHERE username=?",
                                  (body.username,)).fetchone()["attempts"]
            if attempts >= 5:
                raise HTTPException(429, "Too many attempts; wait one minute",
                                    headers={"Retry-After": "60"})
            db.execute("INSERT INTO login_attempts VALUES (?,?)", (body.username, now))
            row = db.execute("SELECT * FROM users WHERE username=?", (body.username,)).fetchone()
        if not password_matches(body.password, row["password_hash"] if row else dummy_hash) or row is None:
            raise HTTPException(401, "Incorrect username or password")
        if accounts_present and row["role"] == "staff":
            with connect(path) as db:
                state = db.execute("SELECT active,deleted FROM staff_accounts WHERE user_id=?", (row["id"],)).fetchone()
                if state and (not state["active"] or state["deleted"]):
                    raise HTTPException(403, "Staff account is inactive")
        raw_token = secrets.token_urlsafe(32)
        with connect(path) as db:
            db.execute("DELETE FROM sessions WHERE expires_at<=?", (now,))
            db.execute("INSERT INTO sessions VALUES (?,?,?)",
                       (token_hash(raw_token), row["id"], now + SESSION_SECONDS))
            db.execute("DELETE FROM login_attempts WHERE username=?", (body.username,))
        return {"access_token": raw_token, "token_type": "bearer", "expires_in": SESSION_SECONDS,
                "username": row["username"], "role": row["role"]}

    @api.post("/api/auth/google")
    def google_login(body: GoogleLogin):
        client_id = os.getenv("GOOGLE_WEB_CLIENT_ID")
        if not client_id:
           raise HTTPException(503, "Google sign-in is not configured")
        try:
           with httpx.Client(timeout=8, follow_redirects=False) as client:
               response = client.get("https://oauth2.googleapis.com/tokeninfo",
                                     params={"id_token": body.id_token})
           if response.status_code != 200:
               raise ValueError("rejected")
           claims = response.json()
        except (httpx.HTTPError, ValueError):
           raise HTTPException(401, "Google sign-in failed")
        if (claims.get("aud") != client_id
               or claims.get("iss") not in ("accounts.google.com", "https://accounts.google.com")
               or str(claims.get("email_verified")).lower() != "true"
               or not claims.get("sub")):
           raise HTTPException(401, "Google sign-in failed")
        sub = str(claims["sub"])
        email = str(claims.get("email") or "").strip().lower()
        now = int(time.time())
        with connect(path) as db:
           if accounts_on:
               begin_order_write(db)
           row = db.execute("SELECT * FROM users WHERE google_sub=?", (sub,)).fetchone()
           if row is None and body.portal == "admin":
               # Staff/admin accounts are never created by Google; they must be linked first.
               if email:
                   row = db.execute("SELECT * FROM users WHERE google_email=? AND google_sub IS NULL "
                                    "AND role IN ('staff','admin')", (email,)).fetchone()
               if row is None:
                   raise HTTPException(403, "This Google account is not linked to a staff or admin account")
               db.execute("UPDATE users SET google_sub=? WHERE id=?", (sub, row["id"]))
           elif row is None:
               db.execute("INSERT INTO users(username,password_hash,role,google_sub) VALUES (?,?,'student',?)",
                          ("google." + sub[-12:], password_hash(secrets.token_urlsafe(32)), sub))
               row = db.execute("SELECT * FROM users WHERE google_sub=?", (sub,)).fetchone()
           if accounts_on:
               from .accounts import remember_google_customer
               remember_google_customer(db, row, claims)
           raw_token = secrets.token_urlsafe(32)
           db.execute("DELETE FROM sessions WHERE expires_at<=?", (now,))
           db.execute("INSERT INTO sessions VALUES (?,?,?)",
                      (token_hash(raw_token), row["id"], now + SESSION_SECONDS))
        return {"access_token": raw_token, "token_type": "bearer", "expires_in": SESSION_SECONDS,
                "username": row["username"], "role": row["role"],
                "display_name": str(claims.get("name") or "").strip()[:60]}

    @api.post("/api/auth/logout", status_code=204)
    def logout(user=Depends(current_user), credentials=Depends(BEARER)):
        with connect(path) as db:
            db.execute("DELETE FROM sessions WHERE token_hash=?", (token_hash(credentials.credentials),))
        return Response(status_code=204)

    @api.get("/api/auth/me")
    def me(user=Depends(current_user)):
        return {"username": user["username"], "role": user["role"]}

    @api.get("/api/menu")
    def menu(user=Depends(current_user)):
        with connect(path) as db:
            query = "SELECT * FROM foods"
            if stalls_on:
                query += " WHERE NOT EXISTS (SELECT 1 FROM stall_foods s WHERE s.food_id=foods.id)"
            rows = db.execute(query + " ORDER BY id").fetchall()
        return [dict(row) for row in rows if user["role"] in ("admin", "staff") or row["stock"] > 0]

    @api.post("/api/orders", status_code=201)
    def place_order(body: NewOrder, user=Depends(current_user)):
        if user["role"] != "student":
            raise HTTPException(403, "Student account required to place an order")
        ids = [line.food_id for line in body.items]
        if len(ids) != len(set(ids)):
            raise HTTPException(422, "Combine duplicate food items")
        with connect(path) as db:
            # Lock before reading stock; simultaneous orders cannot oversell.
            begin_order_write(db)
            previous = db.execute("SELECT * FROM orders WHERE user_id=? AND request_id=?",
                                  (user["id"], str(body.request_id))).fetchone()
            if previous:
                old = {item["food"]["id"]: item["quantity"] for item in json.loads(previous["items"])}
                new = {line.food_id: line.quantity for line in body.items}
                if previous["customer"] != body.customer or old != new:
                    raise HTTPException(409, "Request ID already used for another order")
                return order_json(previous)
            stall_id = None
            stall_name = None
            if stalls_on:
                sellers = set()
                for line in body.items:
                    mapping = db.execute("SELECT stall_id FROM stall_foods WHERE food_id=?", (line.food_id,)).fetchone()
                    sellers.add(mapping["stall_id"] if mapping else None)
                if len(sellers) != 1:
                    raise HTTPException(409, "Checkout one stall at a time")
                stall_id = sellers.pop()
                if stall_id:
                    seller = db.execute("SELECT name FROM stalls WHERE id=? AND active=1", (stall_id,)).fetchone()
                    if not seller:
                        raise HTTPException(409, "This stall is not accepting orders")
                    stall_name = seller["name"]
            items = []
            total = 0
            for line in body.items:
                food = db.execute("SELECT * FROM foods WHERE id=?", (line.food_id,)).fetchone()
                if food is None or food["stock"] < line.quantity:
                    raise HTTPException(409, "An item is unavailable; refresh the menu")
                snapshot = dict(food)
                snapshot.pop("stock")
                if stall_id is not None:
                    snapshot["stall_id"] = stall_id
                    snapshot["stall_name"] = stall_name
                items.append({"food": snapshot, "quantity": line.quantity})
                total += food["price_centavos"] * line.quantity
                db.execute("UPDATE foods SET stock=stock-? WHERE id=?", (line.quantity, line.food_id))
            number = "CG-" + uuid.uuid4().hex[:12].upper()
            now = int(time.time())
            db.execute("INSERT INTO orders VALUES (?,?,?,?,?,'PLACED',?,?)",
                       (number, user["id"], body.customer, json.dumps(items), total, now, str(body.request_id)))
            if stall_id is not None:
                db.execute("INSERT INTO stall_orders VALUES (?,?)", (number, stall_id))
            if accounts_on:
                from .accounts import record_order_event
                record_order_event(db, number, "PLACED")
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'ORDER_PLACED',?,?)",
                       (user["id"], number, now))
            result = db.execute("SELECT * FROM orders WHERE number=?", (number,)).fetchone()
            return order_json(result)

    @api.get("/api/orders")
    def orders(user=Depends(current_user)):
        with connect(path) as db:
            if user["role"] == "student":
                rows = db.execute("SELECT * FROM orders WHERE user_id=? ORDER BY created_at DESC,number DESC",
                                  (user["id"],)).fetchall()
            elif stalls_on and user["role"] == "staff":
                rows = db.execute("SELECT * FROM orders WHERE NOT EXISTS "
                                  "(SELECT 1 FROM stall_orders s WHERE s.order_number=orders.number) "
                                  "ORDER BY created_at DESC,number DESC").fetchall()
            elif accounts_on and user["role"] == "admin":
                rows = db.execute("SELECT * FROM orders WHERE NOT EXISTS "
                                  "(SELECT 1 FROM admin_order_archives a WHERE a.order_number=orders.number) "
                                  "ORDER BY created_at DESC,number DESC").fetchall()
            else:
                rows = db.execute("SELECT * FROM orders ORDER BY created_at DESC,number DESC").fetchall()
        return [order_json(row) for row in rows]

    @api.patch("/api/orders/{number}/status")
    def advance(number: str, body: StatusChange, user=Depends(current_user)):
        if enabled and body.status == "COMPLETED":
            raise HTTPException(409, "Verify the pickup PIN and confirm cash through the collection endpoint")
        with connect(path) as db:
            begin_order_write(db)
            authorize_order(db, user, number)
            row = db.execute("SELECT * FROM orders WHERE number=?", (number,)).fetchone()
            if row is None:
                raise HTTPException(404, "Order not found")
            index = STATUSES.index(row["status"])
            if index == len(STATUSES) - 1 or STATUSES[index + 1] != body.status:
                raise HTTPException(409, "Order must advance one step at a time")
            db.execute("UPDATE orders SET status=? WHERE number=?", (body.status, number))
            if accounts_on:
                from .accounts import record_order_event
                record_order_event(db, number, body.status)
            # COMPLETED means the staff member explicitly confirms cash receipt and collection.
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,?,?,?)",
                       (user["id"], "STATUS_" + body.status, number, int(time.time())))
            return order_json(db.execute("SELECT * FROM orders WHERE number=?", (number,)).fetchone())

    @api.patch("/api/menu/{food_id}/stock")
    def stock(food_id: str, body: StockChange, user=Depends(admin)):
        with connect(path) as db:
            if stalls_on and db.execute("SELECT 1 FROM stall_foods WHERE food_id=?", (food_id,)).fetchone():
                raise HTTPException(403, "Stall stock must be updated by its authorized managers")
            if db.execute("UPDATE foods SET stock=? WHERE id=?", (body.stock, food_id)).rowcount != 1:
                raise HTTPException(404, "Food not found")
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'STOCK_UPDATED',?,?)",
                       (user["id"], food_id, int(time.time())))
        return {"id": food_id, "stock": body.stock}

    @api.get("/api/reports/orders")
    def export(format: Literal["json", "csv", "xml"] = "json", user=Depends(admin)):
        with connect(path) as db:
            rows = db.execute("SELECT number,user_id,total_centavos,status,created_at FROM orders "
                              "ORDER BY created_at DESC").fetchall()
        records = [{"number": row["number"], "student_id": "student-***" + str(row["user_id"])[-2:],
                    "total_centavos": row["total_centavos"], "status": row["status"],
                    "created_at": row["created_at"]} for row in rows]
        if format == "json":
            return records
        if format == "csv":
            buffer = io.StringIO()
            writer = csv.DictWriter(buffer, fieldnames=["number", "student_id", "total_centavos", "status", "created_at"])
            writer.writeheader()
            writer.writerows(records)
            return Response(buffer.getvalue(), media_type="text/csv",
                            headers={"Content-Disposition": 'attachment; filename="orders.csv"'})
        root = Element("orders")
        for record in records:
            node = SubElement(root, "order")
            for key, value in record.items():
                SubElement(node, key).text = str(value)
        return Response(tostring(root, encoding="utf-8"), media_type="application/xml")

    @api.get("/api/audit")
    def audit(user=Depends(admin)):
        with connect(path) as db:
            return [dict(row) for row in db.execute("SELECT * FROM audit ORDER BY id DESC LIMIT 500")]

    @api.get("/api/operating-days")
    def operating_days(start: date, count: int = Query(default=1, ge=1, le=30),
                       user=Depends(current_user)):
        # No fabricated holiday fallback: upstream failures are explicit and retryable.
        years = {start.year, (start + timedelta(days=120)).year}
        holidays = set()
        try:
            with httpx.Client(timeout=8, follow_redirects=False) as client:
                for year in sorted(years):
                    response = client.get(f"https://date.nager.at/api/v3/PublicHolidays/{year}/PH")
                    response.raise_for_status()
                    payload = response.json()
                    if not isinstance(payload, list):
                        raise ValueError("Holiday response must be a list")
                    for item in payload:
                        holidays.add(date.fromisoformat(item["date"]))
        except (httpx.HTTPError, ValueError, KeyError, TypeError):
            raise HTTPException(503, "Holiday service unavailable; please retry")
        day = start
        result = []
        for _ in range(120):
            if day.weekday() < 5 and day not in holidays:
                result.append(day.isoformat())
                if len(result) == count:
                    return {"operating_days": result, "source": "Nager.Date"}
            day += timedelta(days=1)
        raise HTTPException(503, "Could not determine operating days")

    if stalls_on:
        from .stalls import install_stalls
        install_stalls(api, path, current_user, order_json, sharing_enabled=accounts_on)

    if accounts_on:
        from .accounts import install_accounts
        def require_account_workflows():
            if not accounts_on:
                raise HTTPException(503, "Account workflows are not enabled")
        install_accounts(api, path, current_user, admin, require_account_workflows)

    if enabled:
        from .pickup import install_pickup
        from .imports import install_imports, configured_keys
        from .automation import daily_summary, summary_bytes
        from .accounts import record_order_event
        install_pickup(api, path, current_user, staff, order_json, authorize_order,
                       event_callback=record_order_event if accounts_on else None)
        install_imports(api, path, admin, configured_keys() if import_keys is None else import_keys)

        @api.get("/api/reports/daily")
        def daily(day: date, format: Literal["json", "csv", "xml"] = "json", user=Depends(admin)):
            media = {"json": "application/json", "csv": "text/csv", "xml": "application/xml"}
            return Response(summary_bytes(daily_summary(path, day), format), media_type=media[format],
                            headers={"Content-Disposition": f'attachment; filename="daily-{day}.{format}"'})

        @api.get("/api/automation/events")
        def job_events(user=Depends(admin)):
            with connect(path) as db:
                return [dict(row) for row in db.execute("SELECT * FROM job_events ORDER BY created_at DESC,id DESC LIMIT 200")]

        @api.get("/api/automation")
        def jobs(user=Depends(admin)):
            with connect(path) as db:
                return [dict(row) for row in db.execute("SELECT * FROM job_runs ORDER BY updated_at DESC LIMIT 200")]

    return api


app = create_app()
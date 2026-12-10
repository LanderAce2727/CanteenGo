"""Real profiles, order notifications, staff accounts, order archives and stall grants."""
import re
import time
from typing import Annotated, Literal
from fastapi import Depends, HTTPException, Response
from pydantic import Field, field_validator
from .database import connect, begin_order_write, INTEGRITY_ERRORS
from .schemas import StrictModel, RegistrationCredentials
from .security import password_hash
from .stalls import valid_image

Text80 = Annotated[str, Field(min_length=1, max_length=80, pattern=r"^[^\x00-\x1f\x7f]+$")]
Email = Annotated[str, Field(max_length=254)]
Phone = Annotated[str, Field(max_length=30, pattern=r"^[+0-9 ()-]*$")]

class ProfileUpdate(StrictModel):
    display_name: Text80
    student_id: Annotated[str, Field(max_length=40)] = ""
    contact_email: Email = ""
    phone: Phone = ""
    photo_base64: Annotated[str, Field(max_length=45000)] = ""

    @field_validator("photo_base64")
    @classmethod
    def image(cls, value):
        return valid_image(value)

    @field_validator("contact_email")
    @classmethod
    def email(cls, value):
        if value and not re.fullmatch(r"[^\s@]+@[^\s@]+\.[^\s@]+", value):
            raise ValueError("Enter a valid contact email")
        return value.lower()

class StaffDetails(StrictModel):
    name: Text80
    job_title: Literal["Cashier", "Food Handler", "Kitchen Staff", "Service Crew"] = "Kitchen Staff"
    email: Email = ""
    phone: Phone = ""
    active: bool = True

class StaffCreate(RegistrationCredentials):
    name: Text80
    job_title: Literal["Cashier", "Food Handler", "Kitchen Staff", "Service Crew"] = "Kitchen Staff"
    email: Email = ""
    phone: Phone = ""
    active: bool = True

class StallGrant(StrictModel):
    account: Annotated[str, Field(min_length=3, max_length=254)]

class ReadStatus(StrictModel):
    status: Literal["PLACED", "PREPARING", "READY", "COMPLETED"]


def audit(db, actor, action, target):
    db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,?,?,?)",
               (actor, action, target, int(time.time())))


def profile_json(db, user):
    row = db.execute("SELECT * FROM customer_profiles WHERE user_id=?", (user["id"],)).fetchone()
    email = db.execute("SELECT email FROM verified_customer_emails WHERE user_id=?", (user["id"],)).fetchone()
    image = db.execute("SELECT image FROM customer_profile_images WHERE user_id=?", (user["id"],)).fetchone()
    return {"photo_base64": image["image"] if image else "", "username": user["username"], "display_name": row["display_name"] if row else user["username"],
            "student_id": row["student_id"] if row else "", "contact_email": row["contact_email"] if row else "",
            "phone": row["phone"] if row else "", "google_email": email["email"] if email else ""}


def remember_google_customer(db, row, claims):
    if row["role"] != "student":
        return
    email = str(claims.get("email") or "").strip().lower()
    if email:
        other = db.execute("SELECT user_id FROM verified_customer_emails WHERE email=?", (email,)).fetchone()
        if other and other["user_id"] != row["id"]:
            raise HTTPException(409, "Google email is already associated with another customer")
        db.execute("INSERT INTO verified_customer_emails VALUES (?,?) ON CONFLICT(user_id) DO UPDATE SET email=excluded.email",
                   (row["id"], email))
    name = str(claims.get("name") or row["username"]).strip()[:80] or row["username"]
    db.execute("INSERT INTO customer_profiles(user_id,display_name) VALUES (?,?) ON CONFLICT(user_id) DO NOTHING",
               (row["id"], name))


def record_order_event(db, number, status):
    db.execute("INSERT INTO order_events VALUES (?,?,?) ON CONFLICT(order_number,status) DO NOTHING",
               (number, status, int(time.time())))


def staff_json(row):
    return {"id": row["id"], "username": row["username"], "name": row["name"] or row["username"],
            "job_title": row["job_title"] or "Kitchen Staff", "email": row["email"] or "",
            "phone": row["phone"] or "", "active": row["active"] is None or bool(row["active"])}


def install_accounts(api, path, current_user, admin, require_enabled):
    def customer(user=Depends(current_user), _=Depends(require_enabled)):
        if user["role"] != "student":
            raise HTTPException(403, "Customer account required")
        return user

    def administrator(user=Depends(admin), _=Depends(require_enabled)):
        return user

    @api.get("/api/profile")
    def profile(user=Depends(customer)):
        with connect(path) as db:
            return profile_json(db, user)

    @api.patch("/api/profile")
    def save_profile(body: ProfileUpdate, user=Depends(customer)):
        with connect(path) as db:
            value = profile_json(db, user) | body.model_dump(exclude_unset=True)
            db.execute("INSERT INTO customer_profiles VALUES (?,?,?,?,?) ON CONFLICT(user_id) DO UPDATE SET "
                       "display_name=excluded.display_name,student_id=excluded.student_id,"
                       "contact_email=excluded.contact_email,phone=excluded.phone",
                       (user["id"], value["display_name"], value["student_id"], value["contact_email"], value["phone"]))
            db.execute("INSERT INTO customer_profile_images VALUES (?,?) ON CONFLICT(user_id) DO UPDATE SET image=excluded.image",
                       (user["id"], value["photo_base64"]))
            audit(db, user["id"], "PROFILE_UPDATED", str(user["id"]))
            return profile_json(db, user)

    @api.get("/api/notifications")
    def notifications(user=Depends(customer)):
        with connect(path) as db:
            rows = db.execute("SELECT o.number,o.status,e.created_at,r.read_at FROM orders o "
                              "LEFT JOIN order_events e ON e.order_number=o.number AND e.status=o.status "
                              "LEFT JOIN notification_reads r ON r.order_number=o.number AND r.status=o.status AND r.user_id=o.user_id "
                              "WHERE o.user_id=? ORDER BY o.created_at DESC,o.number DESC LIMIT 500", (user["id"],)).fetchall()
            titles = {"PLACED": "Order placed", "PREPARING": "Your order is being prepared",
                      "READY": "Your order is ready!", "COMPLETED": "Order collected"}
            return [{"number": r["number"], "status": r["status"], "title": titles[r["status"]],
                     "message": f"Order {r['number']}: {r['status'].lower()}.",
                     "created_at": r["created_at"], "unread": r["read_at"] is None} for r in rows]

    @api.post("/api/notifications/read-all", status_code=204)
    def read_all(user=Depends(customer)):
        with connect(path) as db:
            db.execute("INSERT INTO notification_reads(user_id,order_number,status,read_at) "
                       "SELECT user_id,number,status,? FROM orders WHERE user_id=? "
                       "ON CONFLICT(user_id,order_number,status) DO NOTHING", (int(time.time()), user["id"]))
        return Response(status_code=204)

    @api.post("/api/notifications/{number}/read", status_code=204)
    def read_one(number: str, body: ReadStatus, user=Depends(customer)):
        with connect(path) as db:
            order = db.execute("SELECT status FROM orders WHERE number=? AND user_id=?", (number, user["id"])).fetchone()
            if not order:
                raise HTTPException(404, "Order not found")
            states = ("PLACED", "PREPARING", "READY", "COMPLETED")
            if states.index(body.status) > states.index(order["status"]):
                raise HTTPException(409, "Cannot mark a future order status as read")
            db.execute("INSERT INTO notification_reads VALUES (?,?,?,?) "
                       "ON CONFLICT(user_id,order_number,status) DO NOTHING",
                       (user["id"], number, body.status, int(time.time())))
        return Response(status_code=204)

    @api.get("/api/admin/report-orders")
    def report_orders(user=Depends(administrator)):
        import json
        with connect(path) as db:
            rows = db.execute("SELECT * FROM orders ORDER BY created_at DESC,number DESC").fetchall()
            return [{"number": r["number"], "customer": r["customer"], "items": json.loads(r["items"]),
                     "total_centavos": r["total_centavos"], "status": r["status"],
                     "created_at": r["created_at"]} for r in rows]

    @api.get("/api/admin/staff")
    def staff_list(user=Depends(administrator)):
        with connect(path) as db:
            rows = db.execute("SELECT u.id,u.username,s.name,s.job_title,s.email,s.phone,s.active "
                              "FROM users u LEFT JOIN staff_accounts s ON s.user_id=u.id "
                              "WHERE u.role='staff' AND (s.deleted IS NULL OR s.deleted=0) ORDER BY u.username").fetchall()
            return [staff_json(r) for r in rows]

    @api.post("/api/admin/staff", status_code=201)
    def create_staff(body: StaffCreate, user=Depends(administrator)):
        encoded = password_hash(body.password)
        try:
            with connect(path) as db:
                begin_order_write(db)
                db.execute("INSERT INTO users(username,password_hash,role) VALUES (?,?,'staff')",
                           (body.username, encoded))
                row = db.execute("SELECT id,username FROM users WHERE username=?", (body.username,)).fetchone()
                db.execute("INSERT INTO staff_accounts VALUES (?,?,?,?,?,?,0)",
                           (row["id"], body.name, body.job_title, body.email, body.phone, int(body.active)))
                audit(db, user["id"], "STAFF_CREATED", str(row["id"]))
                return dict(row)
        except INTEGRITY_ERRORS:
            raise HTTPException(409, "Username already registered")

    @api.patch("/api/admin/staff/{staff_id}")
    def edit_staff(staff_id: int, body: StaffDetails, user=Depends(administrator)):
        with connect(path) as db:
            begin_order_write(db)
            row = db.execute("SELECT id FROM users WHERE id=? AND role='staff'", (staff_id,)).fetchone()
            deleted = db.execute("SELECT deleted FROM staff_accounts WHERE user_id=?", (staff_id,)).fetchone()
            if not row or (deleted and deleted["deleted"]):
                raise HTTPException(404, "Staff account not found")
            db.execute("INSERT INTO staff_accounts VALUES (?,?,?,?,?,?,0) ON CONFLICT(user_id) DO UPDATE SET "
                       "name=excluded.name,job_title=excluded.job_title,email=excluded.email,"
                       "phone=excluded.phone,active=excluded.active",
                       (staff_id, body.name, body.job_title, body.email, body.phone, int(body.active)))
            if not body.active:
                db.execute("DELETE FROM sessions WHERE user_id=?", (staff_id,))
            audit(db, user["id"], "STAFF_UPDATED", str(staff_id))
        return {"id": staff_id}

    @api.delete("/api/admin/staff/{staff_id}", status_code=204)
    def remove_staff(staff_id: int, user=Depends(administrator)):
        with connect(path) as db:
            begin_order_write(db)
            row = db.execute("SELECT username FROM users WHERE id=? AND role='staff'", (staff_id,)).fetchone()
            if not row:
                raise HTTPException(404, "Staff account not found")
            db.execute("INSERT INTO staff_accounts VALUES (?,?,'Kitchen Staff','','',0,1) "
                       "ON CONFLICT(user_id) DO UPDATE SET active=0,deleted=1", (staff_id, row["username"]))
            db.execute("DELETE FROM sessions WHERE user_id=?", (staff_id,))
            audit(db, user["id"], "STAFF_REMOVED", str(staff_id))
        return Response(status_code=204)

    @api.delete("/api/admin/orders/{number}", status_code=204)
    def archive_order(number: str, user=Depends(administrator)):
        with connect(path) as db:
            begin_order_write(db)
            order = db.execute("SELECT status FROM orders WHERE number=?", (number,)).fetchone()
            if not order:
                raise HTTPException(404, "Order not found")
            if order["status"] != "COMPLETED":
                raise HTTPException(409, "Only completed orders can be removed from the admin list")
            db.execute("INSERT INTO admin_order_archives VALUES (?,?,?) ON CONFLICT(order_number) DO NOTHING",
                       (number, user["id"], int(time.time())))
            audit(db, user["id"], "ADMIN_ORDER_ARCHIVED", number)
        return Response(status_code=204)

    def owner(db, stall_id, user):
        row = db.execute("SELECT owner_id FROM stalls WHERE id=?", (stall_id,)).fetchone()
        if not row or row["owner_id"] != user["id"]:
            raise HTTPException(403, "Only the stall owner can manage access")

    @api.get("/api/stalls/{stall_id}/members")
    def members(stall_id: str, user=Depends(customer)):
        with connect(path) as db:
            owner(db, stall_id, user)
            return [dict(r) for r in db.execute(
                "SELECT u.id,u.username FROM stall_members m JOIN users u ON u.id=m.user_id "
                "WHERE m.stall_id=? ORDER BY u.username", (stall_id,)).fetchall()]

    @api.post("/api/stalls/{stall_id}/members", status_code=201)
    def grant(stall_id: str, body: StallGrant, user=Depends(customer)):
        account = body.account.strip().lower()
        with connect(path) as db:
            begin_order_write(db)
            owner(db, stall_id, user)
            if "@" in account:
                row = db.execute("SELECT u.id FROM users u JOIN verified_customer_emails e ON e.user_id=u.id "
                                 "WHERE e.email=? AND u.role='student'", (account,)).fetchone()
            else:
                row = db.execute("SELECT id FROM users WHERE username=? AND role='student'", (account,)).fetchone()
            if not row:
                raise HTTPException(404, "Customer not found. Google customers must sign in once after this update; you can also use their username.")
            if row["id"] == user["id"]:
                raise HTTPException(409, "You already own this stall")
            db.execute("INSERT INTO stall_members VALUES (?,?,?,?) ON CONFLICT(stall_id,user_id) DO NOTHING",
                       (stall_id, row["id"], user["id"], int(time.time())))
            audit(db, user["id"], "STALL_ACCESS_GRANTED", stall_id + ":" + str(row["id"]))
        return {"user_id": row["id"]}

    @api.delete("/api/stalls/{stall_id}/members/{member_id}", status_code=204)
    def revoke(stall_id: str, member_id: int, user=Depends(customer)):
        with connect(path) as db:
            begin_order_write(db)
            owner(db, stall_id, user)
            db.execute("DELETE FROM stall_members WHERE stall_id=? AND user_id=?", (stall_id, member_id))
            audit(db, user["id"], "STALL_ACCESS_REVOKED", stall_id + ":" + str(member_id))
        return Response(status_code=204)

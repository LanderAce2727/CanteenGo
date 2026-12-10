"""Owner-issued, staff-redeemed pickup PINs. No plaintext PIN persistence."""
import secrets
import time
from fastapi import Depends, HTTPException
from pydantic import BaseModel, ConfigDict, Field, StrictBool
from .database import connect, begin_order_write
from .security import password_hash, password_matches

PIN_TTL = 900
MAX_ATTEMPTS = 5
ISSUE_COOLDOWN = 60

class Collection(BaseModel):
    model_config = ConfigDict(extra="forbid")
    pin: str = Field(pattern=r"^[0-9]{6}$")
    cash_confirmed: StrictBool

def install_pickup(api, path, current_user, staff, order_json, authorize_order=None, event_callback=None):
    @api.post("/api/orders/{number}/pickup-pin")
    def issue(number: str, user=Depends(current_user)):
        now = int(time.time())
        pin = f"{secrets.randbelow(1000000):06d}"
        encoded = password_hash(pin)
        with connect(path) as db:
            begin_order_write(db)
            order = db.execute("SELECT * FROM orders WHERE number=?", (number,)).fetchone()
            if not order or order["user_id"] != user["id"] or user["role"] != "student":
                raise HTTPException(404, "Order not found")
            if order["status"] != "READY":
                raise HTTPException(409, "A pickup PIN is available when the order is ready")
            old = db.execute("SELECT * FROM pickup_codes WHERE order_number=?", (number,)).fetchone()
            if old and now - old["issued_at"] < ISSUE_COOLDOWN:
                raise HTTPException(429, "Wait one minute before replacing the pickup PIN")
            db.execute("INSERT INTO pickup_codes(order_number,pin_hash,issued_at,expires_at,attempts) "
                       "VALUES (?,?,?,?,0) ON CONFLICT(order_number) DO UPDATE SET "
                       "pin_hash=excluded.pin_hash,issued_at=excluded.issued_at,"
                       "expires_at=excluded.expires_at,attempts=0",
                       (number, encoded, now, now + PIN_TTL))
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'PICKUP_PIN_ISSUED',?,?)",
                       (user["id"], number, now))
        return {"number": number, "pin": pin, "expires_at": now + PIN_TTL}

    @api.post("/api/orders/{number}/collect")
    def collect(number: str, body: Collection, user=Depends(current_user)):
        if not body.cash_confirmed:
            raise HTTPException(422, "Confirm receipt of cash before collection")
        now = int(time.time())
        error = None
        result = None
        with connect(path) as db:
            begin_order_write(db)
            if authorize_order is not None:
                authorize_order(db, user, number)
            elif user["role"] not in ("staff", "admin"):
                raise HTTPException(403, "Staff access required")
            order = db.execute("SELECT * FROM orders WHERE number=?", (number,)).fetchone()
            code = db.execute("SELECT * FROM pickup_codes WHERE order_number=?", (number,)).fetchone()
            if not order:
                raise HTTPException(404, "Order not found")
            if order["status"] != "READY" or not code or code["redeemed_at"] is not None:
                raise HTTPException(409, "Order is not ready or has already been collected")
            if code["expires_at"] <= now:
                raise HTTPException(410, "Pickup PIN expired; ask the customer to generate a new one")
            if code["attempts"] >= MAX_ATTEMPTS:
                raise HTTPException(429, "Pickup PIN locked; ask the customer to generate a new one")
            if not password_matches(body.pin, code["pin_hash"]):
                db.execute("UPDATE pickup_codes SET attempts=attempts+1 WHERE order_number=?", (number,))
                db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'PICKUP_PIN_FAILED',?,?)",
                           (user["id"], number, now))
                error = HTTPException(400, "Incorrect pickup PIN")
            else:
                db.execute("UPDATE pickup_codes SET redeemed_at=?,paid_at=?,paid_by=? WHERE order_number=?",
                           (now, now, user["id"], number))
                db.execute("UPDATE orders SET status='COMPLETED' WHERE number=?", (number,))
                if event_callback is not None:
                    event_callback(db, number, "COMPLETED")
                db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'CASH_PAID_AND_COLLECTED',?,?)",
                           (user["id"], number, now))
                result = order_json(db.execute("SELECT * FROM orders WHERE number=?", (number,)).fetchone())
        # Raise after committing the failed attempt; raising inside the transaction rolls it back.
        if error:
            raise error
        return result

"""Authenticated Tabuan stalls. Ownership is separate from global staff/admin roles."""
import base64
import re
import time
import uuid
from fastapi import Depends, HTTPException
from pydantic import Field, StrictBool, field_validator
from .database import connect, begin_order_write, INTEGRITY_ERRORS
from .schemas import StrictModel
from typing import Annotated

VERSION = "002_tabuan_stalls"
SCHEMA = """
CREATE TABLE IF NOT EXISTS stalls (
 id TEXT PRIMARY KEY, owner_id BIGINT NOT NULL UNIQUE REFERENCES users(id),
 name TEXT NOT NULL, description TEXT NOT NULL, logo TEXT NOT NULL,
 active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1)), created_at BIGINT NOT NULL
);
CREATE TABLE IF NOT EXISTS stall_foods (
 food_id TEXT PRIMARY KEY REFERENCES foods(id), stall_id TEXT NOT NULL REFERENCES stalls(id)
);
CREATE INDEX IF NOT EXISTS stall_foods_stall ON stall_foods(stall_id);
CREATE TABLE IF NOT EXISTS stall_orders (
 order_number TEXT PRIMARY KEY REFERENCES orders(number), stall_id TEXT NOT NULL REFERENCES stalls(id)
);
CREATE INDEX IF NOT EXISTS stall_orders_stall ON stall_orders(stall_id);
CREATE TABLE IF NOT EXISTS stall_food_images (
 food_id TEXT PRIMARY KEY REFERENCES foods(id), image TEXT NOT NULL
);
"""

def migrate_stalls(path):
    from .migrations import require_schema
    require_schema(path)
    with connect(path) as db:
        begin_order_write(db)
        for statement in SCHEMA.split(";"):
            if statement.strip():
                db.execute(statement)
        db.execute("INSERT INTO technical_migrations VALUES (?) ON CONFLICT(version) DO NOTHING", (VERSION,))

def require_stalls(path):
    with connect(path) as db:
        if not db.execute("SELECT 1 FROM technical_migrations WHERE version=?", (VERSION,)).fetchone():
            raise RuntimeError("Apply the explicit Tabuan migration before enabling stalls")

def valid_image(value):
    """Accept only small JPEG thumbnails with bounded frame dimensions; never file paths/SVG."""
    if not value:
        return ""
    try:
        raw = base64.b64decode(value, validate=True)
        if len(raw) > 32768 or not raw.startswith(b"\xff\xd8") or not raw.endswith(b"\xff\xd9"):
            raise ValueError()
        index = 2
        while index + 4 <= len(raw):
            if raw[index] != 255:
                raise ValueError()
            marker = raw[index + 1]
            index += 2
            if marker == 255:
                index -= 1
                continue
            if marker in (216, 217) or 208 <= marker <= 215:
                continue
            length = int.from_bytes(raw[index:index + 2], "big")
            if length < 2 or index + length > len(raw):
                raise ValueError()
            if marker in (192, 193, 194):
                height = int.from_bytes(raw[index + 3:index + 5], "big")
                width = int.from_bytes(raw[index + 5:index + 7], "big")
                if length < 8 or not 1 <= width <= 512 or not 1 <= height <= 512:
                    raise ValueError()
                return value
            if marker == 218:
                break
            index += length
    except (ValueError, TypeError):
        pass
    raise ValueError("Use a JPEG thumbnail up to 32 KiB and 512 pixels")

Name = Annotated[str, Field(min_length=1, max_length=80, pattern=r"^[^\x00-\x1f\x7f]+$")]
Description = Annotated[str, Field(max_length=500, pattern=r"^[^\x00-\x08\x0b\x0c\x0e-\x1f\x7f]*$")]

class StallFood(StrictModel):
    name: Name
    description: Description = ""
    category: Annotated[str, Field(min_length=1, max_length=40)] = "Meals"
    price_centavos: Annotated[int, Field(strict=True, ge=1, le=100000)]
    stock: Annotated[int, Field(strict=True, ge=0, le=10000)] = 0
    image_base64: Annotated[str, Field(max_length=45000)] = ""

    @field_validator("image_base64")
    @classmethod
    def image(cls, value):
        return valid_image(value)

class NewStall(StrictModel):
    name: Name
    description: Description = ""
    logo_base64: Annotated[str, Field(max_length=45000)] = ""
    menu: list[StallFood] = Field(default_factory=list, max_length=30)

    @field_validator("logo_base64")
    @classmethod
    def logo(cls, value):
        return valid_image(value)

class StallProfile(StrictModel):
    name: Name
    description: Description = ""
    logo_base64: Annotated[str, Field(max_length=45000)] = ""
    active: StrictBool = True

    @field_validator("logo_base64")
    @classmethod
    def logo(cls, value):
        return valid_image(value)

def can_manage(db, stall, user, sharing_enabled=False):
    if stall["owner_id"] == user["id"]:
        return True
    return bool(sharing_enabled and db.execute(
        "SELECT 1 FROM stall_members WHERE stall_id=? AND user_id=?", (stall["id"], user["id"])).fetchone())

def stall_json(row, user, management=False):
    owner = row["owner_id"] == user["id"]
    return {"id": row["id"], "name": row["name"], "description": row["description"],
            "logo_base64": row["logo"], "active": bool(row["active"]),
            "is_owner": owner, "can_manage": owner or management}

def owned(db, stall_id, user, sharing_enabled=False):
    row = db.execute("SELECT * FROM stalls WHERE id=?", (stall_id,)).fetchone()
    if not row or not can_manage(db, row, user, sharing_enabled):
        raise HTTPException(404, "Stall not found or not managed by this account")
    return row

def authorize_operator(db, user, number, sharing_enabled=False):
    row = db.execute("SELECT s.* FROM stall_orders o JOIN stalls s ON s.id=o.stall_id "
                     "WHERE o.order_number=?", (number,)).fetchone()
    if row:
        if not can_manage(db, row, user, sharing_enabled):
            raise HTTPException(403, "Only authorized stall managers can manage this order")
    elif user["role"] not in ("staff", "admin"):
        raise HTTPException(403, "Staff access required")

def add_food(db, stall_id, body):
    identifier = "s-" + uuid.uuid4().hex
    db.execute("INSERT INTO foods VALUES (?,?,?,?,?,'🍽',?)",
               (identifier, body.name, body.description, body.category, body.price_centavos, body.stock))
    db.execute("INSERT INTO stall_foods VALUES (?,?)", (identifier, stall_id))
    db.execute("INSERT INTO stall_food_images VALUES (?,?)", (identifier, body.image_base64))
    return identifier

def foods(db, stall_id, user, sharing_enabled=False):
    stall = db.execute("SELECT * FROM stalls WHERE id=?", (stall_id,)).fetchone()
    if not stall or (not stall["active"] and not can_manage(db, stall, user, sharing_enabled)):
        raise HTTPException(404, "Stall not available")
    rows = db.execute("SELECT f.*,m.stall_id,i.image AS image_base64 FROM foods f "
                      "JOIN stall_foods m ON m.food_id=f.id LEFT JOIN stall_food_images i ON i.food_id=f.id "
                      "WHERE m.stall_id=? ORDER BY f.name,f.id", (stall_id,)).fetchall()
    return [dict(row) | {"stall_name": stall["name"]} for row in rows
            if row["stock"] > 0 or can_manage(db, stall, user, sharing_enabled)]

def install_stalls(api, path, current_user, order_json, sharing_enabled=False):
    @api.get("/api/stalls")
    def listing(user=Depends(current_user)):
        with connect(path) as db:
            if user["role"] == "admin":
                rows = db.execute("SELECT * FROM stalls ORDER BY created_at,id").fetchall()
            elif sharing_enabled:
                rows = db.execute("SELECT * FROM stalls WHERE active=1 OR owner_id=? OR EXISTS "
                                  "(SELECT 1 FROM stall_members m WHERE m.stall_id=stalls.id AND m.user_id=?) "
                                  "ORDER BY created_at,id", (user["id"], user["id"])).fetchall()
            else:
                rows = db.execute("SELECT * FROM stalls WHERE active=1 OR owner_id=? ORDER BY created_at,id",
                                  (user["id"],)).fetchall()
            return [stall_json(row, user, can_manage(db, row, user, sharing_enabled)) for row in rows]

    @api.post("/api/stalls", status_code=201)
    def register(body: NewStall, user=Depends(current_user)):
        if user["role"] != "student":
            raise HTTPException(403, "Register your stall from a customer account")
        identifier = "stall-" + uuid.uuid4().hex
        try:
            with connect(path) as db:
                begin_order_write(db)
                db.execute("INSERT INTO stalls VALUES (?,?,?,?,?,1,?)",
                           (identifier, user["id"], body.name, body.description, body.logo_base64, int(time.time())))
                for item in body.menu:
                    add_food(db, identifier, item)
                db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'STALL_REGISTERED',?,?)",
                           (user["id"], identifier, int(time.time())))
                return stall_json(db.execute("SELECT * FROM stalls WHERE id=?", (identifier,)).fetchone(), user)
        except INTEGRITY_ERRORS:
            raise HTTPException(409, "This customer account already has a stall")

    @api.patch("/api/stalls/{stall_id}")
    def profile(stall_id: str, body: StallProfile, user=Depends(current_user)):
        with connect(path) as db:
            begin_order_write(db)
            owned(db, stall_id, user, sharing_enabled)
            db.execute("UPDATE stalls SET name=?,description=?,logo=?,active=? WHERE id=?",
                       (body.name, body.description, body.logo_base64, int(body.active), stall_id))
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'STALL_PROFILE_UPDATED',?,?)",
                       (user["id"], stall_id, int(time.time())))
            return stall_json(db.execute("SELECT * FROM stalls WHERE id=?", (stall_id,)).fetchone(), user, True)

    @api.get("/api/stalls/{stall_id}/menu")
    def menu(stall_id: str, user=Depends(current_user)):
        with connect(path) as db:
            return foods(db, stall_id, user, sharing_enabled)

    @api.post("/api/stalls/{stall_id}/menu", status_code=201)
    def create_food(stall_id: str, body: StallFood, user=Depends(current_user)):
        with connect(path) as db:
            begin_order_write(db)
            owned(db, stall_id, user, sharing_enabled)
            count = db.execute("SELECT COUNT(*) AS n FROM stall_foods WHERE stall_id=?", (stall_id,)).fetchone()["n"]
            if count >= 200:
                raise HTTPException(409, "A stall can have at most 200 menu items")
            identifier = add_food(db, stall_id, body)
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'STALL_MENU_ADDED',?,?)",
                       (user["id"], identifier, int(time.time())))
            return next(item for item in foods(db, stall_id, user, sharing_enabled) if item["id"] == identifier)

    @api.patch("/api/stalls/{stall_id}/menu/{food_id}")
    def edit_food(stall_id: str, food_id: str, body: StallFood, user=Depends(current_user)):
        with connect(path) as db:
            begin_order_write(db)
            owned(db, stall_id, user, sharing_enabled)
            if not db.execute("SELECT 1 FROM stall_foods WHERE food_id=? AND stall_id=?", (food_id, stall_id)).fetchone():
                raise HTTPException(404, "Menu item not found in this stall")
            db.execute("UPDATE foods SET name=?,description=?,category=?,price_centavos=?,stock=? WHERE id=?",
                       (body.name, body.description, body.category, body.price_centavos, body.stock, food_id))
            db.execute("INSERT INTO stall_food_images VALUES (?,?) ON CONFLICT(food_id) DO UPDATE SET image=excluded.image",
                       (food_id, body.image_base64))
            db.execute("INSERT INTO audit(actor,action,target,created_at) VALUES (?,'STALL_MENU_UPDATED',?,?)",
                       (user["id"], food_id, int(time.time())))
            return next(item for item in foods(db, stall_id, user, sharing_enabled) if item["id"] == food_id)

    @api.get("/api/stalls/{stall_id}/orders")
    def orders(stall_id: str, user=Depends(current_user)):
        with connect(path) as db:
            owned(db, stall_id, user, sharing_enabled)
            rows = db.execute("SELECT o.* FROM orders o JOIN stall_orders s ON s.order_number=o.number "
                              "WHERE s.stall_id=? ORDER BY o.created_at DESC,o.number DESC", (stall_id,)).fetchall()
            return [order_json(row) for row in rows]

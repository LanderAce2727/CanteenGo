"""Additive account/workflow schema; apply explicitly, never on server startup."""
from .database import connect, begin_order_write
from .stalls import require_stalls

VERSION = "003_accounts_workflows"
SCHEMA = """
CREATE TABLE IF NOT EXISTS customer_profiles (
 user_id BIGINT PRIMARY KEY REFERENCES users(id), display_name TEXT NOT NULL,
 student_id TEXT NOT NULL DEFAULT '', contact_email TEXT NOT NULL DEFAULT '',
 phone TEXT NOT NULL DEFAULT ''
);
CREATE TABLE IF NOT EXISTS customer_profile_images (
 user_id BIGINT PRIMARY KEY REFERENCES users(id), image TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS verified_customer_emails (
 user_id BIGINT PRIMARY KEY REFERENCES users(id), email TEXT NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS staff_accounts (
 user_id BIGINT PRIMARY KEY REFERENCES users(id), name TEXT NOT NULL,
 job_title TEXT NOT NULL, email TEXT NOT NULL, phone TEXT NOT NULL,
 active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1)),
 deleted INTEGER NOT NULL DEFAULT 0 CHECK(deleted IN (0,1))
);
CREATE TABLE IF NOT EXISTS stall_members (
 stall_id TEXT NOT NULL REFERENCES stalls(id), user_id BIGINT NOT NULL REFERENCES users(id),
 granted_by BIGINT NOT NULL REFERENCES users(id), created_at BIGINT NOT NULL,
 PRIMARY KEY(stall_id,user_id)
);
CREATE INDEX IF NOT EXISTS stall_members_user ON stall_members(user_id);
CREATE TABLE IF NOT EXISTS order_events (
 order_number TEXT NOT NULL REFERENCES orders(number), status TEXT NOT NULL,
 created_at BIGINT NOT NULL, PRIMARY KEY(order_number,status)
);
CREATE TABLE IF NOT EXISTS notification_reads (
 user_id BIGINT NOT NULL REFERENCES users(id), order_number TEXT NOT NULL REFERENCES orders(number),
 status TEXT NOT NULL, read_at BIGINT NOT NULL, PRIMARY KEY(user_id,order_number,status)
);
CREATE TABLE IF NOT EXISTS admin_order_archives (
 order_number TEXT PRIMARY KEY REFERENCES orders(number), actor BIGINT NOT NULL REFERENCES users(id),
 archived_at BIGINT NOT NULL
);
"""

def migrate_accounts(path):
    require_stalls(path)
    with connect(path) as db:
        begin_order_write(db)
        for statement in SCHEMA.split(";"):
            if statement.strip():
                db.execute(statement)
        db.execute("INSERT INTO technical_migrations(version) VALUES (?) ON CONFLICT(version) DO NOTHING", (VERSION,))

def require_accounts(path):
    with connect(path) as db:
        if not db.execute("SELECT 1 FROM technical_migrations WHERE version=?", (VERSION,)).fetchone():
            raise RuntimeError("Apply migration 003 before enabling account workflows")

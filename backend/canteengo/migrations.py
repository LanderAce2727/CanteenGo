"""Additive technical schema. Never run implicitly during application startup."""
import argparse
import os
from pathlib import Path
from .database import connect, begin_order_write, is_postgres

VERSION = "001_integrations_pickup"
SCHEMA = """
CREATE TABLE IF NOT EXISTS technical_migrations (version TEXT PRIMARY KEY);
CREATE TABLE IF NOT EXISTS pickup_codes (
 order_number TEXT PRIMARY KEY REFERENCES orders(number), pin_hash TEXT NOT NULL,
 issued_at BIGINT NOT NULL, expires_at BIGINT NOT NULL, attempts INTEGER NOT NULL DEFAULT 0,
 redeemed_at BIGINT, paid_at BIGINT, paid_by BIGINT REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS import_runs (
 id TEXT PRIMARY KEY, source TEXT NOT NULL, kind TEXT NOT NULL, nonce TEXT NOT NULL,
 digest TEXT NOT NULL, status TEXT NOT NULL, accepted INTEGER NOT NULL, rejected INTEGER NOT NULL,
 skipped INTEGER NOT NULL, created_at BIGINT NOT NULL, UNIQUE(source,nonce)
);
CREATE TABLE IF NOT EXISTS import_rejections (
 run_id TEXT NOT NULL REFERENCES import_runs(id), row_number INTEGER NOT NULL, reason TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS external_records (
 source TEXT NOT NULL, external_id TEXT NOT NULL, digest TEXT NOT NULL, PRIMARY KEY(source,external_id)
);
CREATE TABLE IF NOT EXISTS external_catalog (
 source TEXT NOT NULL, sku TEXT NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL,
 category TEXT NOT NULL, price_centavos INTEGER NOT NULL CHECK(price_centavos>0),
 synced_at BIGINT NOT NULL, PRIMARY KEY(source,sku)
);
CREATE TABLE IF NOT EXISTS import_events (
 id TEXT PRIMARY KEY, source TEXT NOT NULL, kind TEXT NOT NULL, reason TEXT NOT NULL, created_at BIGINT NOT NULL
);
CREATE TABLE IF NOT EXISTS counter_sales (
 source TEXT NOT NULL, reference TEXT NOT NULL, food_id TEXT NOT NULL REFERENCES foods(id),
 quantity INTEGER NOT NULL CHECK(quantity>0), total_centavos INTEGER NOT NULL CHECK(total_centavos>0),
 sold_at BIGINT NOT NULL, PRIMARY KEY(source,reference)
);
CREATE TABLE IF NOT EXISTS job_events (
 id TEXT PRIMARY KEY, job_key TEXT NOT NULL, status TEXT NOT NULL,
 attempt INTEGER NOT NULL, created_at BIGINT NOT NULL, error TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS job_runs (
 job_key TEXT PRIMARY KEY, status TEXT NOT NULL, attempts INTEGER NOT NULL,
 lease_until BIGINT NOT NULL, updated_at BIGINT NOT NULL, error TEXT NOT NULL
);
"""

def migrate(path):
    """Caller must supply an explicit development/test or approved deployment target."""
    with connect(path) as db:
        begin_order_write(db)
        for statement in SCHEMA.split(";"):
            if statement.strip():
                db.execute(statement)
        db.execute("INSERT INTO technical_migrations(version) VALUES (?) ON CONFLICT(version) DO NOTHING", (VERSION,))

def require_schema(path):
    with connect(path) as db:
        row = db.execute("SELECT version FROM technical_migrations WHERE version=?", (VERSION,)).fetchone()
        if not row:
            raise RuntimeError("Technical migration 001 is required before enabling features")

def postgres_sql(tabuan=False, accounts=False):
    """Render an additive, atomic script without reading credentials or connecting."""
    parts = [
        "-- CanteenGo additive migrations. Select the intended Neon branch/database first.",
        "-- Existing public tables users, foods and orders must already exist.",
        "BEGIN;",
        "SELECT pg_advisory_xact_lock(731204313);",
        "LOCK TABLE orders, foods IN SHARE ROW EXCLUSIVE MODE;",
        SCHEMA.strip(),
        f"INSERT INTO technical_migrations(version) VALUES ('{VERSION}') ON CONFLICT(version) DO NOTHING;",
    ]
    if tabuan or accounts:
        from .stalls import SCHEMA as stall_schema, VERSION as stall_version
        parts.extend([stall_schema.strip(),
                      f"INSERT INTO technical_migrations(version) VALUES ('{stall_version}') ON CONFLICT(version) DO NOTHING;"])
    if accounts:
        from .account_migration import SCHEMA as account_schema, VERSION as account_version
        parts.extend([account_schema.strip(),
                      f"INSERT INTO technical_migrations(version) VALUES ('{account_version}') ON CONFLICT(version) DO NOTHING;"])
    parts.append("COMMIT;")
    return "\n\n".join(parts) + "\n"


def main():
    parser = argparse.ArgumentParser(description="Apply additive migration to an explicitly selected database")
    choice = parser.add_mutually_exclusive_group(required=True)
    choice.add_argument("--sqlite", help="Existing local SQLite database")
    choice.add_argument("--test-postgres", action="store_true", help="Use TEST_DATABASE_URL only")
    choice.add_argument("--print-postgres-sql", action="store_true", help="Print SQL for Neon SQL Editor; never connect")
    parser.add_argument("--tabuan", action="store_true", help="Also apply additive stall ownership tables")
    parser.add_argument("--accounts", action="store_true", help="Also apply additive profiles/staff/notifications/access tables")
    args = parser.parse_args()
    if args.print_postgres_sql:
        print(postgres_sql(args.tabuan, args.accounts), end="")
        return
    target = os.environ.get("TEST_DATABASE_URL") if args.test_postgres else args.sqlite
    if not target or (args.test_postgres and not is_postgres(target)):
        parser.error("An explicit dedicated test database is required")
    if args.sqlite and not Path(target).is_file():
        parser.error("Initialize the local database first")
    migrate(target)
    if args.tabuan or args.accounts:
        from .stalls import migrate_stalls
        migrate_stalls(target)
    if args.accounts:
        from .account_migration import migrate_accounts
        migrate_accounts(target)
    print("Additive migration applied")

if __name__ == "__main__":
    main()

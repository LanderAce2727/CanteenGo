-- CanteenGo additive migrations. Select the intended Neon branch/database first.

-- Existing public tables users, foods and orders must already exist.

BEGIN;

SELECT pg_advisory_xact_lock(731204313);

LOCK TABLE orders, foods IN SHARE ROW EXCLUSIVE MODE;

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

INSERT INTO technical_migrations(version) VALUES ('001_integrations_pickup') ON CONFLICT(version) DO NOTHING;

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

INSERT INTO technical_migrations(version) VALUES ('002_tabuan_stalls') ON CONFLICT(version) DO NOTHING;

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

INSERT INTO technical_migrations(version) VALUES ('003_accounts_workflows') ON CONFLICT(version) DO NOTHING;

COMMIT;

# Enable stall registration on the existing Render + Neon deployment

Prepared 2026-12-09. No production migration, deployment or environment change has
been performed by the agent. Keep the current service, database, accounts and secrets.

## 1. Publish the reviewed code

From the project root, review `git status`, then:
```powershell
git add app backend/canteengo/migrations.py backend/migrations backend/tests/test_migration_sql.py docs
git commit -m "feat: enable Tabuan rollout and update CanteenGo branding"
git push origin main
```
Earlier staged stall/backend files are included in the commit. This does not
automatically deploy the existing Render service because automatic deploys are off.
Do not commit backend/.env or local.properties. Do not apply the retained safety
stash again: its feature work is already present.

## 2. Test the migration on a separate Neon branch

In Neon Console, open the EXISTING CanteenGo project:
1. Open Branches -> New branch.
2. Create a separate test branch, preferably schema-only, from the production schema.
3. Open SQL Editor and select that TEST branch and the same database/schema as the API.
4. Open backend/migrations/enable_tabuan_postgres.sql in the repository.
5. Copy the whole SQL file into SQL Editor and run it.
6. Run it a second time to check that repeated execution succeeds.
7. Verify:
```sql
SELECT version FROM technical_migrations ORDER BY version;
SELECT count(*) AS stalls FROM stalls;
```
Expect versions 001_integrations_pickup and 002_tabuan_stalls, and zero stalls.
Dedicated PostgreSQL API/concurrency testing is still a separate verification step.
Do not point automated tests at production or at a branch containing real student data.

## 3. Preserve a recovery point, then apply to the existing production database

Before changing production, create a named Neon recovery branch from current data
(e.g. before-tabuan-2026-12-09), or use your verified backup procedure. Check your
plan's branch limits first. Keep the production branch and DATABASE_URL unchanged.

In SQL Editor, deliberately select the existing PRODUCTION branch and API database.
Record current row counts:
```sql
SELECT 'users' AS table_name, count(*) AS rows FROM users
UNION ALL SELECT 'foods', count(*) FROM foods
UNION ALL SELECT 'orders', count(*) FROM orders;
```
Run the complete backend/migrations/enable_tabuan_postgres.sql file.
It creates additional tables/indexes and records migration versions inside one
transaction. It does not delete/reset data, seed menus, change passwords, or rewrite
prices/inventory. It briefly locks order/food writes; choose a quiet period.
Recheck the versions and row counts. Stop and investigate any SQL error; do not
enable feature flags if the migration failed. Existing live writes can change
counts naturally, so do not treat those as migration-generated records.

To reproduce the SQL from its canonical definitions without connecting to any DB:
```powershell
cd backend
.\.venv\Scripts\python.exe -m canteengo.migrations --print-postgres-sql --tabuan
```
No Render shell, paid one-off job, or database URL in chat is required.

## 4. Enable and deploy on the EXISTING Render service

1. Open Render Dashboard -> CanteenGo-api -> Environment.
2. Preserve DATABASE_URL, GOOGLE_WEB_CLIENT_ID and existing secrets.
3. Add these variables ONLY after successful migration:
   - CANTEENGO_TECHNICAL_FEATURES = 1
   - CANTEENGO_STALLS = 1
4. Keep Root Directory = backend.
5. Keep Build Command = pip install -r requirements.txt.
6. Keep Start Command:
```text
python -m uvicorn canteengo.app:app --host 0.0.0.0 --port $PORT --workers 1
```
7. Save the environment settings and deploy the latest main commit using
   Save, rebuild, and deploy or Manual Deploy -> Deploy latest commit.
8. Wait for Application startup complete and Live. Do not create a new database/service.

Free Render services do not provide the dashboard Shell/pre-deploy features used
by some paid-hosting tutorials. Apply the SQL through Neon as above instead.

## 5. Verify on the phone

Open:
https://canteengo-api-rzl0.onrender.com/api/health

Expect status=ok, secure_pickup=true and tabuan=true. Wait for the service to wake
if it has been idle. If these flags are false/missing, verify the deployed commit
and variables; do not keep registering accounts.

Install app/build/outputs/apk/debug/app-debug.apk from the updated build.
Sign out and sign in again: capabilities are loaded during sign-in.
Use a CUSTOMER account to open Tabuan -> plus -> Register Your Stall.
Admin/staff accounts cannot register a customer-owned stall.
One customer account can own one stall. Enter at least one menu item with a positive
price and stock above zero if it should be visible to customers immediately.

Verify with another customer/device:
- Only the selected stall's menu appears.
- A placed order appears in that stall owner's Orders tab and the customer's history.
- The owner advances preparation to Ready.
- The customer generates the pickup PIN.
- The owner enters the PIN and confirms cash received to collect once.

All staff/owners using secure pickup need the updated APK. Once enabled, do not
switch off technical features as a casual rollback: that restores the legacy
collection flow. Keep collection paused and review recovery if a rollout fails.

## Logo and actual verification

The supplied new logo is stored portably in app/branding/canteengo_logo.png.base64.
The Gradle generateBrandLogo task generates a 512px PNG resource during builds.
It is used by customer/admin login, signup, Welcome and the launcher icon; the
collaborator's horizontal toolbar wordmark is preserved. No Downloads path, new
dependency or signing/client-ID change is committed.

Test results are recorded in TECHNICAL_TEST_RESULTS.md. Phone registration and
PostgreSQL rollout are not claimed successful until the external steps are completed.

References:
- https://render.com/docs/free
- https://render.com/docs/ssh
- https://neon.com/docs/manage/branches

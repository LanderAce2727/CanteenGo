# Technical integration and pickup setup

## Tabuan stalls — local implementation (2026-12-08)

New additive migration `002_tabuan_stalls` lives in backend/canteengo/stalls.py.
It adds stalls, stall_foods, stall_orders and stall_food_images; it does not rewrite
existing tables, prices, stock, accounts or orders. Startup only checks migrations.
No migration has been applied to production.

Local isolated sandbox: from backend run `.venv/Scripts/python.exe -m canteengo.sandbox init`,
then use the existing sandbox server procedure. The initializer applies 001 and 002
only to its explicit development.sqlite3 target. For an initialized local test file:
`.venv/Scripts/python.exe -m canteengo.migrations --sqlite <test-file> --tabuan`.
For a dedicated test PostgreSQL target, use `--test-postgres --tabuan` with private
TEST_DATABASE_URL; never point tests at production. Review backup/restore and test
PostgreSQL before any separately approved production migration.

Activation requires BOTH CANTEENGO_TECHNICAL_FEATURES=1 and CANTEENGO_STALLS=1 after
the migrations exist. Flags default off; do not enable stalls without secure PIN
collection. No Render configuration/environment was changed in this work.

Authenticated routes:
- GET/POST /api/stalls; POST registers one owned stall per customer.
- PATCH /api/stalls/{id}; owner/admin profile, logo and availability.
- GET/POST /api/stalls/{id}/menu; owner/admin may add items.
- PATCH /api/stalls/{id}/menu/{food_id}; owner/admin item price/stock/photo.
- GET /api/stalls/{id}/orders; owner/admin only.
- Existing order status and PIN/cash collection routes authorize the owning stall.
  Canteen staff remains limited to canteen orders; admin can manage both.

Android: TabuanScreen -> StallDetailsScreen or StallRegistrationScreen ->
StallManagementScreen (Profile/Menu/Orders). New data/Stall.kt and StallImages.kt
support typed data and bounded JPEG thumbnails; no camera permission/dependency.
An empty backend produces an empty Tabuan list, not demo stalls. A cart can contain
items from one seller only. Customers keep the existing order history/status/PIN UI.

Google API restoration: app.py's Google handler matches origin/fellrose-api exactly;
GoogleSignIn.kt is unchanged. Google is hidden on Admin Login. First-time customer
creation, stable google_sub and display name follow the friend's implementation.
Live Google OAuth configuration/account-picker completion still needs verification.

Suggested eventual commit: feat: add owned Tabuan stalls and restore Google API.
No commit, push, deployment or production migration was performed for this work.



Integration branch: feature/secure-imports-pickup-pin. On 2026-12-08 the user authorized local integration with the API/UI changes merged into origin/main at bd02a3b. The earlier feature work was saved as local commit 41173e4. See SESSION_STATUS.md for final merge/verification state. Existing Render API, Neon data and private environment values remain untouched; no push or deployment is authorized.

## What changed

- A separate FastAPI menu provider in menu_provider/ owns its own catalog.json. Its initial eight entries are a snapshot of the existing sample canteen menu, not random public food data. It has no database connection or dependency on the internal menu endpoint.
- Partner JSON is normalized into external_catalog, separate from foods. Synchronization NEVER changes the internal menu, prices or stock. Admin Reports can inspect staged partner data.
- Synthetic supplier CSV represents delivery stock increments. Synthetic counter-sales XML represents separate cash sales and corresponding stock decrements. These are demonstrations, not verified real suppliers or POS systems. Import them only into the sandbox.
- Valid signed stock deltas are transactional. Existing record IDs are deduplicated; changed delivery/sale IDs are rejected. Unknown SKUs, invalid values and insufficient stock are rejected.
- Signed import bundles bind source, format, timestamp, nonce and SHA-256 payload digest using HMAC-SHA256. Source/format keys are separate environment secrets. Five-minute timestamp tolerance and durable source/nonce uniqueness prevent replay.
- Six-digit pickup PINs are issued by the backend to the owning student only when READY. Salted PBKDF2 hashes are stored, never plaintext. PINs expire after 15 minutes, lock after five failed attempts, and can be replaced after a 60-second cooldown.
- Staff/admin must submit a valid PIN and cash_confirmed=true to collect. Status, payment, redemption and audit updates commit together. The ordinary status endpoint cannot complete an order when technical features are enabled.
- PINs stay in Android memory, clear on logout, and can be regenerated after process death. They are excluded from orders, reports and staff listings. Existing colors/navigation/layouts are preserved.
- QR scanning/generation is not implemented; the source/dependency scan found no QR library or QR-only camera permission. PIN substitution still requires instructor confirmation.

## Classmate API/UI integration — 2026-12-08

The Google sign-in and new UI layouts are retained. Both password and Google sessions use the same role/capability setup, so secure pickup remains available through either sign-in path. Admin Orders and Reports now receive actual server orders instead of demo records in online mode; export and integration callbacks remain connected. Staff/stall management screens are explicitly marked as local-only previews. Cash pickup is the supported checkout flow; the GCash/QR placeholder was removed and drop-off is unavailable.

The incoming legacy integration.py/CLI is retained alongside the signed-bundle pipeline:
- Legacy csv_inventory uses item_code,restock_qty. Stock increments are capped at 10000.
- Legacy xml_catalog normalizes IDs to lowercase and may add new foods, but refuses existing IDs to protect prices/stock.
- Legacy manifests require a private CANTEENGO_HMAC_SECRET of at least 32 bytes, a current timestamp (five-minute tolerance), exact digest/signature, and a safe basename. There is no built-in signing key.
- The same manifest ID or payload digest cannot be processed twice. XML DTD/entities, oversized files, path traversal and symlink source files are rejected.
- Directory synchronization accepts only active students, never grants staff/admin roles and never sets a shared/default password. Newly provisioned accounts need a separate credential setup before password login; existing credentials are preserved. Rejected raw student data is not logged.
- Use only one import format/pipeline for each delivery/event. Legacy CSV lacks delivery IDs and is not a substitute for the delivery_id-based canonical supplier format.
- Legacy run-import, sync-students and daily-summary require --database explicitly. sign-file does not initialize or connect to the configured database.

Example isolated legacy commands from backend (configure the secret privately first):

```powershell
.\.venv\Scripts\python.exe -m canteengo.cli run-import --database runtime/development.sqlite3 --drop-dir runtime/legacy-inbox
.\.venv\Scripts\python.exe -m canteengo.cli daily-summary --database runtime/development.sqlite3
```

Google configuration must use the same WEB client ID in Android ServerConfig and GOOGLE_WEB_CLIENT_ID on the backend. Privileged Google identities must be explicitly linked by the administrator; authoritative Gmail/Workspace email is required for initial email-based linking. Claims are checked for audience, issuer, expiry, verified email and subject, and portal roles are enforced on the server. The classmate's tokeninfo adapter is retained; Google recommends its authentication library for production verification, so that remains a production hardening item alongside real account-picker/SHA configuration checks. See [Google token verification guidance](https://developers.google.com/identity/gsi/web/guides/verify-google-id-token). No live Google account or production database was used during this merge.

## Safe local setup (PowerShell)

Run these commands from backend. Use the existing virtual environment; dependencies were not upgraded.

```powershell
.\.venv\Scripts\python.exe -m canteengo.sandbox --database runtime/development.sqlite3 init
.\.venv\Scripts\python.exe -m canteengo.sandbox --database runtime/development.sqlite3 create-user --username teststudent --role student
.\.venv\Scripts\python.exe -m canteengo.sandbox --database runtime/development.sqlite3 create-user --username teststaff --role staff
.\.venv\Scripts\python.exe -m canteengo.sandbox --database runtime/development.sqlite3 create-user --username testadmin --role admin
$env:CANTEENGO_DEV_DB = "runtime/development.sqlite3"
.\.venv\Scripts\python.exe -m uvicorn canteengo.sandbox:create_dev_app --factory --host 127.0.0.1 --port 8001
```

The sandbox helper requires a local file named development.sqlite3 and never chooses DATABASE_URL. Its factory passes that explicit target, even when private backend/.env contains production credentials. No default accounts/passwords are embedded.

Android still points at the existing hosted service. Do not change shared ServerConfig just for local API testing. Phone verification of new controls needs a separately approved staging backend or a temporary local development configuration.

## Prepare signed synthetic files

In a separate PowerShell terminal in backend, generate independent ephemeral development keys without printing them:

```powershell
$env:SUPPLIER_TEST_KEY = .\.venv\Scripts\python.exe -c "import secrets; print(secrets.token_hex(32))"
$env:COUNTER_TEST_KEY = .\.venv\Scripts\python.exe -c "import secrets; print(secrets.token_hex(32))"
$env:CATALOG_SIGNING_KEY = .\.venv\Scripts\python.exe -c "import secrets; print(secrets.token_hex(32))"
$env:CANTEENGO_IMPORT_KEYS = @{
  "supplier_demo/supplier_csv" = $env:SUPPLIER_TEST_KEY
  "counter_demo/counter_xml" = $env:COUNTER_TEST_KEY
  "campus_catalog/catalog_json" = $env:CATALOG_SIGNING_KEY
} | ConvertTo-Json -Compress
.\.venv\Scripts\python.exe -m canteengo.source_bundle --source supplier_demo --kind supplier_csv --input ../integration_sources/supplier.csv --output runtime/inbox/supplier.bundle.json --key-env SUPPLIER_TEST_KEY
.\.venv\Scripts\python.exe -m canteengo.source_bundle --source counter_demo --kind counter_xml --input ../integration_sources/counter-sales.xml --output runtime/inbox/counter.bundle.json --key-env COUNTER_TEST_KEY
.\.venv\Scripts\python.exe -m canteengo.automation --sqlite runtime/development.sqlite3 --inbox runtime/inbox --reports runtime/reports --once
```

Import within five minutes of signing. Source CSV/XML and signed files are synthetic; never send them to production. The bundle signer uses exclusive output creation. Prepare a new filename for subsequent deliveries; do not reuse delivery/sale IDs for changed records.

For the dev API to accept manual signed uploads, start it in a terminal containing CANTEENGO_IMPORT_KEYS too. These environment values are per terminal. Do not paste them in chat or commit them. The signed bundle may be sent unchanged as the JSON body of POST /api/imports by an authenticated admin.

The inbox uses an OS file lock, processing claims, archive and rejected directories. A restart can recover a committed-but-not-archived bundle without applying its stock delta twice. Invalid bundles are quarantined and logged; valid documents retain rejected row numbers/reasons. Database failures roll back the batch and leave its file for retry.

## Separate provider deployment (not performed)

After you explicitly authorize publishing the branch, create a NEW Render Python Web Service for menu_provider. Do not recreate or edit the existing CanteenGo API or Neon database.

| Setting | Value |
| --- | --- |
| Root Directory | menu_provider |
| Build Command | pip install -r requirements.txt |
| Start Command | python -m uvicorn provider:app --host 0.0.0.0 --port $PORT |
| Health Check | /health |
| Instance | Free, subject to workspace quotas |
| Automatic deployment | Off |
| Secret environment | CATALOG_SIGNING_KEY: a new random secret of at least 32 bytes |
| Python | 3.13.14 |

menu_provider/render.yaml is a separate service blueprint, not a replacement for root render.yaml. The catalog is read-only repository JSON; changing it requires an authorized provider deployment. It is not dependent on ephemeral uploaded files.

Configure the same provider secret privately under campus_catalog/catalog_json in the STAGING worker's CANTEENGO_IMPORT_KEYS. Set CANTEENGO_CATALOG_URL to https://YOUR-NEW-PROVIDER.onrender.com/catalog. Do not set it to the internal /api/menu endpoint.

Render Free services sleep and have ephemeral files; two services share the workspace's free hours. A free sleeping web service cannot host a dependable always-running scheduler or permanent archives. Run the worker on a team machine with persistent storage, or choose an approved external scheduled worker later. Monitor workspace quotas; no paid service is provisioned here.

Official references checked 2026-12-07:
- [Render FastAPI deployment](https://render.com/docs/deploy-fastapi)
- [Render free service limits](https://render.com/docs/free)

## Scheduling and reports

```powershell
.\.venv\Scripts\python.exe -m canteengo.automation --sqlite runtime/development.sqlite3 --inbox runtime/inbox --reports runtime/reports --interval 3600
```

Keep this terminal running, or configure Windows Task Scheduler to invoke --once against this SAME isolated database and persistent inbox/reports directories. Use absolute paths in Task Scheduler. No task is installed automatically. Do not run multiple workers on different machines against a shared folder without shared OS locking support.

The worker has durable job keys, leases, failure records, bounded retries and backoff. It polls signed source bundles and optionally the HTTPS provider. Daily summaries use Philippine business-day boundaries, count collected/paid mobile orders plus imported counter sales, include rejected records/imports, failed jobs and current low-stock items, and omit customer names/PINs. Legacy completed orders without payment timestamps are explicitly excluded rather than inventing payment dates.

JSON/CSV/XML files are written atomically. Daily API reports are recalculated from current records, including late imports; archived scheduled summaries are snapshots. For a historical refresh, an admin can request GET /api/reports/daily?day=YYYY-MM-DD&format=json|csv|xml.

## Migration and production gate

New features are OFF unless CANTEENGO_TECHNICAL_FEATURES=1; /api/health exposes secure_pickup. Android uses this capability to preserve compatibility with the currently deployed API.

Migration: backend/canteengo/migrations.py, version 001_integrations_pickup. It adds tables only:
technical_migrations, pickup_codes, import_runs, import_rejections, external_records, external_catalog, import_events, counter_sales, job_runs, job_events.

No existing table, account, password, order, price, stock or environment variable is reset. The normal server startup does NOT apply this migration. The sandbox initializer applies it only to its explicit development SQLite file.

Before any production rollout:
1. Supply a separate PostgreSQL test database via TEST_DATABASE_URL; never use the production URL for tests.
2. Verify migration, concurrent orders/imports/collection and deployment startup there. Existing PostgreSQL tests use isolated random schemas; new technical tests currently run on temporary SQLite.
3. Review an actual backup/restore procedure and the additive migration against the existing schema.
4. Obtain explicit permission for the production migration and deployment. Keep the existing DATABASE_URL and other secrets.
5. Apply the reviewed migration through a controlled administrative process, then enable CANTEENGO_TECHNICAL_FEATURES=1 and deploy the approved code. A coordinated APK update enables the new screens.
6. Verify roles, PIN expiry/attempt limits/payment, import permissions and phone workflows before accepting real orders.

Do not disable secure pickup after adoption as a routine rollback: legacy mode permits the old collection flow. Pause collection and review rollback safely instead. Production migration/activation is deliberately not automated by this change.

## API additions

All new routes require authentication. Import/catalog/job/daily-report routes require admin; collection requires staff/admin; PIN issuance requires the owning student.

- POST /api/orders/{number}/pickup-pin (no body)
- POST /api/orders/{number}/collect: {"pin":"six digits","cash_confirmed":true}
- POST /api/imports: signed source envelope
- GET /api/imports: latest 200 runs
- GET /api/imports/{run_id}/rejections: row rejection details
- GET /api/import-events: file/security failures and rejected rows
- GET /api/catalog/external: staged independent catalog
- GET /api/automation: latest 200 job results
- GET /api/automation/events: durable attempt/success/failure history
- GET /api/reports/daily?day=YYYY-MM-DD&format=json|csv|xml

The internal GET /api/menu, existing auth/contracts, Nager.Date endpoint and order exports remain available. Stock-out items are now visible to staff/admin so inventory can be replenished; student menus still omit them.

## Files and technical ownership

- Backend/security: backend/canteengo/{app,pickup,imports,migrations,automation,sandbox,source_bundle}.py.
- Provider owner: menu_provider/{provider.py,catalog.json,requirements.txt,render.yaml}.
- Source owner: integration_sources/{supplier.csv,counter-sales.xml}; replace synthetic inputs only after real source validation.
- Android owner: data/{CanteenApi,DemoMenu}.kt, ui/{CanteenViewModel,CanteenGoApp}.kt, ui/screens/{OrdersScreen,StaffDashboardScreen,AdminScreen,CloudInventoryScreen,PickupControls,IntegrationPanel}.kt.
- QA: backend/tests/{test_technical,test_integration_extended,test_worker_cli,test_source_fixtures}.py; tests cover the provider contract, signatures, mapping, replay, role checks, PIN lifecycle, cash confirmation, concurrency, rollback, reports and archives.
- Supporting changes: .gitignore, backend/.env.example and current technical status/deployment/session notes.

Suggested eventual commit message: feat: add signed independent imports and secure pickup PINs.
Original feature work was saved as local commit 41173e4 for the authorized integration. See SESSION_STATUS.md for current merge state; no push or deployment has been performed.

## Actual verification

Full backend regression: 115 passed, 37 PostgreSQL cases skipped (197.99s). Additional worker CLI and actual source fixtures: 3 passed (4.72s). Android debug build succeeded; 5 unit tests passed. Pickup PIN and collection previews rendered. See [TECHNICAL_TEST_RESULTS.md](TECHNICAL_TEST_RESULTS.md) for exact coverage and limitations.

## Remaining verification

Separate live provider deployment, PostgreSQL technical-feature tests, approved worker hosting/scheduling, phone runtime journeys, and production migration/activation remain pending. Original instructor PDFs/Word reference files were not found locally, so formal academic compliance cannot be verified. QR-to-PIN substitution requires instructor confirmation. No surveys, rating sheets or presentation materials were implemented.

# CanteenGo session handoff — updated 2026-12-10

## Current — customer/staff/stall access workflows

Work started from clean main 59a2af7. Connected the existing customer Profile/Edit
Profile and Notifications designs to authenticated persistent APIs; added consistent
five-tab customer navigation, removed connected top Back controls, implemented real
admin staff creation/edit/deactivation, orders-only staff preparation, completed-order
admin archiving, owner-only stall management and owner-controlled delegation.
Google credential helper/client ID remain unchanged. No new dependency/permission.

Migration 003_accounts_workflows and CANTEENGO_ACCOUNTS=1 are required for new account
features. See [CUSTOMER_STAFF_WORKFLOWS.md](CUSTOMER_STAFF_WORKFLOWS.md) for precise
existing-Neon/Render steps and manual acceptance checks. The user reported prior
001/002 migrations and two older flags succeeded; this supersedes their older
pending status below, but does not prove new 003 activation.
Android assembleDebug + testDebugUnitTest succeeded (5 passed). Profile/EditProfile,
Notifications, Admin Staff/Orders, shared navigation and Staff Preparation previews
rendered. Full backend regression results are recorded in TECHNICAL_TEST_RESULTS.md.
New PostgreSQL/physical-phone flows remain unverified. No commit/push, production
migration, environment change or deployment performed.

Historical entries below describe prior states; use this entry for current behavior.


## Latest — new logo and free-hosting Tabuan rollout

Applied the supplied artwork from the user's Downloads PNG as the launcher icon
and Welcome/customer/admin login/signup logo. Original artwork is checked in as
app/branding/canteengo_logo.png.base64; the cacheable Gradle generateBrandLogo task
produces a compact 512px PNG in generated resources. No machine-specific source
path or library upgrade. Existing toolbar wordmark/design is preserved.

Stall registration remains blocked ONLINE until the user publishes the code,
applies additive migrations 001/002 and enables BOTH technical/stall flags.
Prepared backend/migrations/enable_tabuan_postgres.sql and docs/ENABLE_TABUAN.md
for the EXISTING Neon SQL Editor and Render Free service. The migration CLI has
--print-postgres-sql --tabuan, which never reads credentials or connects.
Do not automatically run against production, reset data, create replacement services,
enable flags before migration, or assume a paid Render shell exists.

Verification: Android assembleDebug/testDebugUnitTest passed (5 tests), Gradle sync
passed, and Welcome/customer Login previews rendered with the new logo after sync.
Targeted migration/stall tests: 24 passed, 1 existing warning in 19.92s.
The prior full 162-pass/39-skip run predates these 3 new migration tests; do not
describe it as a newly executed 165-pass suite. PostgreSQL/phone rollout still pending.
First logo build found a color-reference linking issue; fixed before passing build.
No commit/push, deployment, production DB write or environment change performed.


## Latest integration — 2026-12-09

GitHub PR #3 merged to main as 5bf8acc. Its published Android code failed
assembleDebug at CanteenGoApp.kt:142 due to a missing Google callback brace.
Local main was fast-forwarded from cb24fbd to 5bf8acc. All existing staged feature
work was backed up in the named Git stash "CanteenGo safety backup before PR3
integration 2026-12-09", then reapplied. The backup is retained; do not apply it again.

Resolved CanteenGoApp.kt and backend/canteengo/app.py through IDE file tools.
Preserved collaborator wordmark, banner removal, inventory design, Orders tabs,
and public home/privacy pages. Preserved local Tabuan routes/ownership, full Google
display name, visible login errors, signed imports/PIN controls and authenticated
Back navigation. Repaired the missing callback brace. The Google API handler is
unchanged from the pre-integration local version requested by the user.

Android assembleDebug/testDebugUnitTest passed after integration: 5 passed.
Full backend regression passed: 162 passed, 39 PostgreSQL skipped, one existing
warning in 225.66s (exit 0). New features still need dedicated PostgreSQL and phone
verification; this is not evidence of production activation.
No commit, push, production migration, environment change or deployment performed.
The temporary PR review worktree was removed. Local feature rollout remains pending.



## Latest work — Google restoration and live Tabuan flows (2026-12-08)

User explicitly requested restoring the friend's Google API. The Google route in
backend/canteengo/app.py now exactly matches origin/fellrose-api. Android's
data/GoogleSignIn.kt was left unchanged. Earlier strengthened Google claim/portal
checks described below are superseded by this restoration. Google is hidden on
Admin Login; existing customer Google identity/display-name behavior is retained.
User subsequently confirmed Google customer login succeeds after creating an
Android OAuth client matching this computer's debug signing SHA-1. This is user
device confirmation; order-history/relogin verification remains pending. No Render
redeployment was needed for the OAuth console change.

Phone Back navigation was updated in ui/CanteenGoApp.kt: authenticated customers,
staff and admins remain at their role dashboard instead of returning to Welcome.
Inner pages retain their normal back destinations. Sign-out and session expiration
still clear the session and allow login. Android debug build and all 5 unit tests
passed after this change; phone Back/gesture verification is pending. Install the
updated APK; no backend redeploy is required for this navigation-only change.

Added real stall registration/profile/logo, owner menu/stock editing, isolated stall
menus and owner order management. No default stalls are seeded. Ownership does not
grant staff/admin roles. Canteen staff cannot operate another stall's orders.
Checkout permits one seller, uses server prices/stock, and customer history includes
stall orders. Collection requires secure PIN and confirmed cash payment.

Current branch main; this feature work is uncommitted. No push, deployment or
production database changes performed. Tests: 162 passed, 39 PostgreSQL skipped,
one existing warning (267.02s). Android assembleDebug succeeded; 5 unit tests passed.
Read TECHNICAL_SETUP.md before activation: explicit additive migration 002 and
CANTEENGO_STALLS=1 are required, alongside secure technical features. Production
health was read-only checked and still reports secure_pickup=false; new stalls
are not live. Dedicated PostgreSQL and phone testing remain pending.



## Latest authorized integration

User requested checking and locally merging feature/secure-imports-pickup-pin with
the classmate's API/UI changes already merged on GitHub. Fetched origin/main at
bd02a3b (PR #2, fellrose-api). Original uncommitted feature work was saved as local
commit 41173e4 before starting the merge, preserving both histories.

The integration retains Google sign-in and the new frontend layouts, reconnects
PIN/cash collection and live admin orders/reports, and keeps both import contracts.
Legacy import security issues were fixed: no default signing key/shared passwords,
timestamp expiry, bounded parsing, replay checks, safe paths, stock caps, no price/
stock overwrite of existing catalog foods, no privileged directory provisioning,
and no raw student rejection logs. Duplicate Google schema setup was removed.
A nested Google-admin test is now collected normally. Google token claims/portal
checks were strengthened; the tokeninfo adapter remains a production review item.

Cash pickup remains supported; incoming GCash/QR placeholders were removed and
drop-off is unavailable. Staff/stall account-management pages remain local-only
previews and are labelled accordingly. They are not completed backend CRUD flows.
Existing student/staff/admin workflows and visual identity are preserved.

Final combined verification: 142 backend tests passed, 39 PostgreSQL cases skipped,
one existing TestClient warning (228.32s). Android assembleDebug succeeded; 5 unit
tests passed. No production database, account, password or environment value changed.
The first Android compile callback issue was fixed; the final build passed.
See TECHNICAL_TEST_RESULTS.md for current results and remaining verification.

Local commit/merge is authorized for THIS request. Publishing/pushing, deployment
and production migrations are still not authorized. Technical features default OFF
until the separately approved migration/activation. PostgreSQL, Google on-device,
provider/worker deployment and phone checks remain pending. Instructor acceptance
of QR-to-PIN substitution remains unconfirmed.

Integration target is local main. Read Git status/log for the final merge commit.
Earlier branch-only/no-commit instructions below are historical and superseded for
this explicitly authorized local merge. Do not auto-push or deploy.

# Previous handoff — 2026-12-07

## Current technical development branch

Branch: feature/secure-imports-pickup-pin, created from clean main at 86de496.
The latest user request requires a branch and prohibits commit, push, merge or
deployment without permission. Earlier main-only notes are historical.

Implemented locally: independent menu_provider API/JSON; synthetic CSV/XML;
signed imports; catalog staging without menu/price overwrite; transactional stock
deltas; replay controls; rejection/history/archive; scheduled jobs and summaries;
secure pickup PIN/cash confirmation; explicit additive migration; Android controls
preserving existing designs. More than 20 meaningful software cases were added.

Render configuration, Neon data and private .env remain untouched. Features default
OFF until migration and explicit activation. Original instructor documents were
unavailable; QR-to-PIN substitution is pending instructor confirmation. No QR
scanning or human evaluation work was implemented.

Verification: 115 backend tests passed, 37 PostgreSQL cases skipped; 3 additional
worker/source tests passed. Final debug build succeeded; 5 Android unit tests passed.
Pickup previews rendered. Read TECHNICAL_TEST_RESULTS.md for coverage and limits.

Read TECHNICAL_SETUP.md and IMPLEMENTATION_STATUS.md for commands, files, results
and staging/phone/rollout blockers. No commit or publication has been performed.
Preserve the existing account notes and private configuration.

The notes below are historical.

# Previous handoff — 2026-11-28

## Latest customer/admin login update

On main, separate Customer Login and Admin Login portal selection/labels are wired
from Welcome through ServerSignInScreen and LoginScreen.
Login form no longer has username/password format, length or blank-input validators;
the backend handles credential validation. Customer signup keeps its username and
password-confirmation checks; it is not available in the admin portal.
LoginPortal accepts student for customer and admin/staff for admin portal.
ViewModel checks authenticated server roles before loading/assigning session data;
wrong-portal sessions are revoked with a message to use the other login.
Server roles remain authoritative; no new privileged-registration endpoint.
Build + unit-test task succeeded in 15s; new portal allowlist tests included.
Customer/Admin/Welcome previews rendered and showed correct labels.
Phone/server journeys remain pending; install updated APK. No backend changes or
Render deployment required for this UI task. Changes are uncommitted/unpushed.
Suggested commit: fix: separate customer and admin login flows.
Preserve the account provisioning notes and private ignored backend/.env.

## Cloud administrator accounts provisioned

On 2026-11-28, CLI creation completed successfully (exit 0) for usernames admin,
staff and admin2, ALL with role admin, per the user's explicit clarification.
Username Admin was normalized to lowercase admin under existing username rules.
Used the user's privately configured Neon DATABASE_URL in ignored backend/.env.
RENDER=true was set for provisioning commands to prohibit accidental SQLite fallback.
Passwords were entered through hidden prompts and stored as hashes, not in source
or this document. Do not create these accounts again or reset them without a request.
Phone login verification remains pending. Account creation itself needs no APK
update or Render redeploy; the deployed API must support the current password rules.
Local main was clean at the start; UI-password commit 6b8d695 was already pushed.
This status update is uncommitted. Never commit backend/.env.

## Latest UI password validation change

User requested backend-only password rules. On main, Login/Signup no longer enforce
password length, composition or blank-password rules; Signup retains confirmation
matching and existing username validation. Password requirement helper text removed.
CanteenApi displays backend validation messages (msg only), without echoing submitted
input/passwords. Backend password policy is unchanged. No new dependencies.
Updated APK must be installed. These edits are uncommitted; no automatic push.
Suggested commit: fix: delegate password validation to the backend.
Build result recorded in TEST_EVIDENCE.md.

## Current main-only workflow

User explicitly requested local commits/merges directly on main, with no PR workflow.
Active branch: main. Integration/password changes were merged locally as 9ed0c8b.
Password commit: 70c0103 ("Password Constraints"), already pushed on integration.
No force push or branch deletion. Agent has not pushed main.
Next action: user runs git push origin main, then deploys latest main in Render.
Future routine work: stay on main, pull --ff-only before editing, commit and push
reviewed work. Preserve teammates' changes; resolve divergence without force pushes.
Earlier PR/integration instructions below are historical and superseded.

## Latest password-policy change

Frontend integration was committed/pushed by the user as 217c655; password changes
were committed/pushed as 70c0103. Both are now merged into local main.
New accounts: 8–128 characters with a letter and number; uppercase/symbols optional.
Backend RegistrationCredentials separates new-account rules from login so legacy
passwords still work. CLI, signup, login bounds and API error copy updated.
Tests: 13 passed in 5.27s; debug APK build passed in 15s; Signup preview rendered.
Cloud and phone verification pending. CLI validation avoids printing passwords.
Backend must be pushed/merged and manually deployed on Render, AND APK rebuilt/
installed, for eight-character registration to work on the phone.
Suggested commit: fix: allow eight-character passwords with letters and numbers.

## Resume here

The user wants brief instructions, one step at a time, and wants to save chat credits.
Read this file before repeating discovery. Inspect Git status before making edits.
Latest work: collaborator frontend dc70bc5 integrated locally on
integration/frontend-cloud. Local checkpoint f3c1c66 preserves preceding changes.
The integration merge was completed by the user. The agent subsequently merged it
into local main at the user's explicit request. No main push has been performed.
Original untracked IDE vcs settings are preserved in a named Git stash.
Debug APK build + existing unit tests passed (4m 22s); Gradle sync succeeded.
Read FRONTEND_INTEGRATION.md for changes, limitations, checklist and Git commands.
Next: push main directly, deploy latest main on Render, install the built APK and
verify phone workflows. No pull request or backend rewrite is needed.

## Current deployment

- Render service: CanteenGo-api, Python 3, Free plan, Oregon (observed in screenshots).
- Neon project: canteengo, PostgreSQL, Free setup, Singapore endpoint.
- Latest user screenshot showed Render "Your service is live", "Application startup
  complete", and Uvicorn listening on port 10000.
- This is screenshot evidence, not an independently executed cloud test.
- Failed deployment was caused by malformed DATABASE_URL: two URLs were concatenated.
  User corrected the value and redeployed successfully.
- A password was exposed in a screenshot. User was instructed to reset it in Neon.
  Completion of password rotation has not been confirmed. Never copy the old secret.
- Public root / returns 404 by design. Test /api/health instead.
- Verified public URL: https://canteengo-api-rzl0.onrender.com (lowercase letter l,
  then digit zero). Direct GET /api/health returned HTTP 200 with status ok.
- User typed rz10 (digit one) instead of rzl0 (letter l), causing HTTP 404.
  Both hosts were checked directly: rz10 returned 404; rzl0 returned 200.
- Registration/login through the corrected URL is still awaiting user confirmation.
- Android Server address: that HTTPS base URL ONLY, without /api or /api/health.
- Browser health check: append /api/health; expect status ok and service CanteenGo.
- Existing installed debug APK accepts HTTPS; changing the server address needs no APK.
- Cloud database is separate from local SQLite. No records were migrated.
- No default account. Register a new synthetic student on the cloud service.

## Immediate next steps

1. Latest source now uses ServerConfig.BASE_URL automatically; the URL field and
   emulator/Wi-Fi hints were removed from ServerSignInScreen. CanteenGoApp supplies
   the verified URL to the ViewModel. Rebuild and install the updated APK to see it.
   Older installed APKs still require manual entry of the verified base URL.
   Build and unit-test task passed after frontend integration; device verification is pending.
2. On phone browser, open that URL + /api/health and wait for status ok.
3. Register/sign in, place an order, sign out/in, confirm saved order remains.
4. Verify persistence after Render restart/redeploy.
5. Provision staff/admin only through the CLI and test role workflows.
6. Test PostgreSQL concurrency and idempotency against a dedicated test database.

Free Render sleeps when idle. Wake it in the browser before app sign-in; current app
timeouts are shorter than a cold start. Computer/Wi-Fi backend is no longer needed
when using the deployed URL.

## Implementation completed

- backend/canteengo/database.py: SQLite locally; PostgreSQL when DATABASE_URL set.
  TLS required; generated IDs; bound parameters; transactional startup seeding;
  PostgreSQL order table locks preserve stock/idempotency; login-attempt lock.
- backend/canteengo/app.py: database target selection, PostgreSQL-compatible queries,
  health checks database access; API JSON contracts retained.
- backend/canteengo/cli.py: supports configured PostgreSQL and duplicate users.
- backend/requirements.txt: added psycopg[binary]==3.3.9.
- render.yaml: Render Free, no disk, one worker, DATABASE_URL supplied privately.
- backend/.env.example and README updated.
- docs/DEPLOYMENT.md: complete deployment/CLI instructions and acceptance checklist.
- docs/TEST_EVIDENCE.md: actual local test results.
- Android session-expiry cleanup was saved in local checkpoint f3c1c66 and retained
  during frontend integration. Its device behavior still needs verification.

Render settings:
- Root Directory: backend
- Build Command: pip install -r requirements.txt
- Start Command: python -m uvicorn canteengo.app:app --host 0.0.0.0 --port $PORT --workers 1
- PYTHON_VERSION: 3.13.14
- DATABASE_URL: private complete Neon URL (one URL, no quotes, no psql prefix)
- Health Check Path: /api/health

## Historical Git checkpoint (before frontend integration)

Local check at handoff:
- Branch feature/free-hosting-postgres tracks origin/feature/free-hosting-postgres.
- Latest local commit: 84ca271 feat: support Neon PostgreSQL and free Render hosting.
- Modified: app/src/main/java/com/example/canteengo/ui/CanteenViewModel.kt.
- Untracked: .idea/vcs.xml. Preserve it.
- User created PR #1; Render screenshot showed merged main deployment commit 66fc034.
  Remote merge inferred from screenshot; local main was not pulled or inspected.
- No agent push/merge. User performed Git operations.
- This handoff file is newly created and needs committing if desired.

## Testing evidence

Full local backend run:
48 passed, 37 skipped, 1 warning in 140.55 seconds, exit 0.
37 API cases passed on SQLite; 11 configuration/adapter/TLS tests passed.
37 live PostgreSQL cases skipped: TEST_DATABASE_URL not configured.
Never call these skipped cases passes.
PostgreSQL startup success is supported by latest Render logs; full cloud role,
concurrency, phone registration and persistence tests remain unverified.
Existing Starlette/httpx deprecation warning remains.
No Android build was run for the backend change.

## Broader project status

Read docs/IMPLEMENTATION_STATUS.md for R1-R18; its deployment checklist predates the
latest screenshots and should be reconciled after actual cloud verification.
Signed imports, independent menu integration, HMAC exchange/replay protection,
QR pickup, automation and evaluation remain incomplete.
Instructor briefing, rating sheet, DNSC reference PDFs/DOCX and starter kit were not
found in the workspace. Do not invent instructor approval or evaluation results.

## Rules

Keep existing architecture and API contracts. Use Android Studio studio_ tools.
Do not expose or commit database URLs/passwords/.env files. No automatic push/merge.
Ask before major architecture/dependency/schema changes; PostgreSQL support was
explicitly approved. Keep guidance concise and perform authorized code work.

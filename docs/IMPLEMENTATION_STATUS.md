# CanteenGo technical implementation status — 2026-12-10

## Customer, staff and delegated stall access

Existing collaborator designs now connect to persistent profiles/photos, own-order
notifications, consistent customer navigation, real admin staff administration and
an orders-only staff page. Completed-order admin deletion archives list visibility
while preserving customer/payment/report/audit history. Only owners and explicitly
granted customers manage a stall; owners alone grant/revoke. Global admins have a
read-only stall directory. Top Back controls removed from connected pages.

R7/R8/R11/R12/R15/R16/R17 gain API integration, validation, authorization and regression
coverage. Android build/5 tests and screen previews passed. See current test report
for backend results. New migration 003, CANTEENGO_ACCOUNTS=1 and PostgreSQL/phone
verification remain required; no production completion is claimed. Existing
001/002 activation was reported by the user. Instructor approval for QR-to-PIN
substitution remains pending. See CUSTOMER_STAFF_WORKFLOWS.md.


## Logo and stall activation preparation — 2026-12-09

New supplied artwork applied to launcher and authentication/Welcome screens.
Android build, 5 unit tests and new-logo previews passed. Added a canonical,
transactional PostgreSQL rollout SQL file and offline migration export command,
plus explicit Neon/Render Free activation instructions. Focused migration/stall
checks: 24 passed. R7/R8/R12/R15/R17 remain locally implemented with PostgreSQL and
phone verification pending; no hosted stall completion or production migration
is claimed. New logo work adds no academic compliance claim.



## Integration update — 2026-12-09

Local main now includes GitHub PR #3 (5bf8acc) plus the preserved local stall,
Google-login UI and Back-navigation work. The PR's missing Google callback brace
was fixed. Collaborator wordmark, inventory styling, public home/privacy pages and
customer Orders tabs are retained. R8/R17 Android build and 5 unit tests passed.
Backend regression passed: 162 passed, 39 PostgreSQL skipped, one existing warning
in 225.66s. No new requirement is declared production-ready.
Migration 002, dedicated PostgreSQL validation and authorized rollout remain pending.



## Latest technical update — 2026-12-08 Tabuan

Supersedes local-only stall claims below: real customer-owned stall registration,
profile/logo, menu/stock editing, isolated menu browsing and owner order dashboard
are implemented locally, preserving the existing design. Existing customer history
and statuses include stall orders; cash plus secure single-use PIN is required for
collection. Roles do not escalate; owner/admin access is checked on the server.
No seeded stalls or cross-seller carts. Feature activation/production rollout pending.

R7/R8/R11/R12/R15/R16/R17 gained stall APIs, Android wiring, ownership/stock checks
and 21 focused test cases. Full backend: 162 passed, 39 PostgreSQL skipped; Android
build and 5 unit tests passed. R15 instructor substitution approval remains pending.
No other R1–R18 status is upgraded to production completion by this local work.

At the user's request, the friend's Google API handler from origin/fellrose-api was
restored exactly; Android Google credential helper unchanged. Google hidden on Admin
Login. Earlier stronger server Google checks are superseded; live customer Google
sign-in remains unverified. Existing display-name/stable-identity behavior retained.
Migration 002 adds stall mapping/profile/image tables only; explicit test execution,
PostgreSQL staging validation and separate approval are required before production.
No production data/environment changes, commit, push or deployment performed.



Branch: feature/secure-imports-pickup-pin, from clean main at 86de496. Existing Render API and Neon PostgreSQL are reported online with prior deployment screenshots. No new live verification, production write or deployment was performed. Existing frontend designs are preserved.

Original briefing/rating PDFs and Word documents were not found locally. IDs retain the preliminary mapping; this is not instructor compliance certification. QR-to-PIN substitution requires instructor approval, pending confirmation. Academic documentation and human evaluation are excluded.

| ID | Technical status | Evidence / remaining verification |
| --- | --- | --- |
| R1 | Implemented and tested locally | imports.py, automation.py, source_bundle.py: signed bounded pipeline, validation, quarantine, row logs, OS lock and archive recovery; production inbox/retention pending |
| R2 | Implemented and tested locally; activation pending | automation.py: configurable worker, durable jobs/events, leases, retries, summaries; persistent scheduled worker not installed |
| R3 | Outside current technical scope | No academic deliverables implemented |
| R4 | Existing cloud online (user evidence); formal criterion unverified | Existing Render/Neon preserved; PIN substitution is not automatically approved |
| R5 | Independent provider and adapter tested locally | menu_provider/provider.py + catalog.json, HTTPS adapter; separate deployment and live connectivity pending |
| R6 | Existing implementation retained | Nager.Date operating-days endpoint and regression tests; no new live upstream check |
| R7 | Existing and new API routes tested locally | app.py, pickup.py, imports.py; new routes require explicit technical activation |
| R8 | Android/API integration implemented; phone verification pending | Existing flows plus PIN, collection dialog and admin integration views; build/unit checks below |
| R9 | Implemented and tested locally | Independent catalog JSON, supplier CSV and counter-sales XML mapped/normalized; synthetic sources, not real organizations |
| R10 | Implemented and tested locally | Existing masked order exports plus daily paid-sales/exception summaries in JSON/CSV/XML |
| R11 | Implemented and tested locally | Strict bodies, request limits, money/quantity/SKU validation, XML DTD/entity rejection, deduplication and stock limits |
| R12 | Existing controls retained and new roles tested | Owner-only PIN, staff/admin collection, admin imports/reports; sessions/password hashes retained |
| R13 | Partial operational verification | Existing HTTPS/TLS/config preserved; backup/monitoring and new service rollout pending |
| R14 | Implemented and tested locally | Source/format HMAC-SHA256, digest, timestamp tolerance, durable nonce replay checks and tampered-file rejection |
| R15 | PIN tested; instructor substitution pending | Unique order reference, 15-minute PIN, five attempts, cooldown, single use, cash confirmation and audit; QR not implemented |
| R16 | Implemented and tested locally | Existing masking/audit plus PIN/payment records, import logs and durable job history; retention policy pending |
| R17 | Expanded automated checks; environment verification partial | Isolated security/integration/concurrency tests and Android build/unit tasks; PostgreSQL features and phone runtime pending |
| R18 | Outside current technical scope | No surveys, scores or human evaluation created |

## Current integration — 2026-12-08

User authorized local integration of feature/secure-imports-pickup-pin with classmate
API/UI changes in origin/main bd02a3b. Feature work saved as 41173e4, with local main
as merge target. Google login/new layouts retained; PIN, inventory, live order/report
callbacks restored. Both import contracts retained and legacy security gaps fixed.

Combined backend results: 142 passed, 39 PostgreSQL cases skipped, one existing
warning (228.32s). Android debug build and 5 unit tests passed. New merge regressions
are in test_merge_security.py; detailed evidence in TECHNICAL_TEST_RESULTS.md.
Google tokeninfo production verification review, live OAuth/phone, separate PostgreSQL,
provider/worker scheduling/deployment and approved technical activation remain pending.
Staff/Stall management pages are local-only design previews, not live CRUD.
No push, production write, account change or deployment was performed.

## Current checklist and technical change log

### 2026-12-07 — Independent imports and secure pickup

- [x] Audit clean main and create requested branch, preserving collaborators' work.
- [x] Inspect deployment, architecture, database, auth, exports, holiday integration and tests.
- [x] Keep root Render config, Neon credentials/data and internal menu contracts.
- [x] Add explicit additive migration, isolated sandbox, provider and synthetic sources.
- [x] Implement signed imports, staging catalog, stock deltas, replay controls, automation and archives.
- [x] Implement secure PIN/cash collection and wire existing Android screens.
- [x] Add more than 20 meaningful software cases; no fabricated results.
- [x] Record final checks: 115 backend passes/37 PostgreSQL skips, 3 additional cases passed, debug build and 5 Android unit tests passed.
- [ ] Dedicated PostgreSQL and phone verification.
- [x] Local commit/merge explicitly requested on 2026-12-08.
- [ ] Publication/push, production migration and deployment remain unauthorized.

Migration 001 adds tables only and is never applied automatically to the deployed database. Technical features default OFF. Partner catalog remains separate from internal menu/prices/inventory; signed delivery/counter-sale transactions apply stock deltas only in explicitly selected targets, currently isolated tests.

Initial backend run: 93 passed, 37 skipped, one existing warning (196.52s).
Focused extended run: 50 passed, one existing warning (51.90s).
First Android assembleDebug + testDebugUnitTest passed (1m12s).
Final full regression: 115 passed, 37 skipped, one existing warning (197.99s). Three additional worker/source cases passed separately (4.72s). Final debug APK build succeeded; 5 Android unit tests passed. Pickup PIN/dialog previews rendered. See TECHNICAL_TEST_RESULTS.md for commands, 57 new cases and verification limits.

Suggested ownership: backend/security reviews migration/PIN/auth; integrations maintains sources/worker; Android verifies phone/design; QA runs separate PostgreSQL/concurrency checks; lead approves rollout.

See [TECHNICAL_SETUP.md](TECHNICAL_SETUP.md) for exact files, source contracts, isolated commands, provider setup and remaining blockers. Historical entries below are superseded where they conflict.

## Development change log

### 2026-11-28 — Password policy update (R11, R12, R17)

- New accounts require at least 8 characters, one letter and one number; symbols
  and uppercase are optional. Existing 128-character maximum retained.
- App signup, backend registration and account CLI use the same policy.
- Login uses length bounds only, preserving older account passwords.
- [x] Targeted backend tests: 13 passed, 1 existing warning (5.27s).
- [x] Updated debug APK built (15s) and Signup preview rendered.
- [ ] Deploy backend update and install updated APK; verify on phone.
- No database migration or existing-account changes.



### 2026-11-28 — Frontend/cloud integration (R8, R11, R12, R17)

- Combined collaborator frontend dc70bc5 with automatic cloud authentication on
  integration/frontend-cloud, preserving a local checkpoint of prior work.
- Wired designed auth, live menu/prices, category/navigation callbacks, cash-only
  checkout and real admin stock updates; local-only menu editing remains demo-only.
- Excluded imported machine-specific emulator selection and retained prior JDK name.
- [x] Debug APK build and existing Android unit-test task passed (4m 22s).
- [x] Gradle sync succeeded; Home/Login/Signup/ServerSignIn/Checkout previews rendered.
- [ ] Phone/server role and order workflows verified.
- See FRONTEND_INTEGRATION.md and TEST_EVIDENCE.md. Requirements remain partial
  until connected workflows and the wider acceptance criteria are verified.



### 2026-11-28 — Free hosting and PostgreSQL support (R4, R8, R12, R13, R17)

- Supersedes the paid SQLite hosting configuration below: Render Free + Neon Free,
  with DATABASE_URL entered privately and no paid disk.
- PostgreSQL schema initialization, bound SQL parameters, TLS connections, generated
  IDs and transaction locks added; local SQLite and API response shapes retained.
- Render refuses to start with missing/invalid DATABASE_URL instead of losing data
  in temporary SQLite storage. Existing SQLite records are not migrated.
- New dependency: psycopg[binary] 3.3.9. Work branch: feature/free-hosting-postgres.
- Existing API suite can also run in isolated PostgreSQL test schemas when a
  dedicated TEST_DATABASE_URL is supplied.
- [x] Implement support and update deployment instructions.
- [x] Local suite: 48 passed, 37 PostgreSQL cases skipped, 1 warning (140.55s).
  Live PostgreSQL is not verified; see TEST_EVIDENCE.md.
- [ ] Verify live Neon connectivity and PostgreSQL concurrency tests.
- [ ] User commits/pushes reviewed changes and deploys the updated branch.
- [ ] Verify phone HTTPS access and restart/redeploy persistence.
- R4/R13/R17 remain incomplete; configuration alone is not deployment evidence.



### 2026-11-28 — Hosted backend preparation (R4, R8, R13, R17)

- Added root `render.yaml`: paid Python service, one worker/instance, persistent
  SQLite disk, health check, pinned Python runtime and manual deploys.
- Added `docs/DEPLOYMENT.md`: deployment, Android URL setup, privileged account
  provisioning, persistence checks and operational limitations.
- No cloud resources created, data migrated, dependencies changed or Git push made.
- [x] Prepare configuration and instructions.
- [ ] Review provider costs and commit/push approved files.
- [ ] Deploy and verify HTTPS, phone connectivity, roles and restart/redeploy persistence.
- R4/R13 remain incomplete until actual cloud verification and remaining controls.



### 2026-11-28 — Expired Android session recovery (R8, R12, R17)

- Implemented: authenticated HTTP 401 responses clear the local session, role, cart,
  orders, report and pending checkout identity. The existing navigation observer
  returns the user to Welcome, with a message requesting sign-in.
- Incorrect credentials during initial sign-in retain their original API error.
  Network errors and HTTP 403 responses do not clear the session.
- Sign-out uses the same local cleanup.
- Verification pending: run the app, sign in, revoke that session from a separate
  authenticated API client, then tap Refresh. Expect Welcome, an expiry message,
  and no previous account data. Sign in again to reload saved server orders.
- Known behavior: unsent cart contents are cleared when the session is invalidated.
- Checklist: [x] implement recovery; [ ] verify on device; [ ] commit reviewed changes.

## Suggested ownership

1. Lead: approval, architecture, emerging technology justification, milestones and final presentation.
2. API developer: maintain backend endpoints, independent menu source and holiday behavior.
3. Integration engineer: CSV/XML mappings, signed imports, exports and scheduled processing.
4. Security engineer: review access controls, import signatures, pickup tokens and deployment.
5. Frontend/QA: Android integration, error/retry flows, previews, test evidence and user guide.

Each member must understand and commit their own contribution. This folder currently has no Git repository.
Do not claim other members authored generated code. Initialize a repository and agree on ownership before collaboration.
Use synthetic data only.

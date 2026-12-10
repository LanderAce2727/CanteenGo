# Technical verification — updated 2026-12-10

## Customer, staff and delegated stall workflows — 2026-12-10

| Executed check | Actual result |
| --- | --- |
| Android Studio :app:assembleDebug :app:testDebugUnitTest --console=plain | Build finished successfully; 5 passed, 0 skipped, 0 failed |
| backend .venv/Scripts/python.exe -m pytest tests -q | 197 passed, 39 skipped, 1 existing warning in 314.01s; exit 0 |
| Profile/EditProfile/Notifications/AdminStaff/AdminOrders/CustomerNavigation/StaffPreparation Compose previews | Rendered successfully |
| Kotlin/Python conflict-marker search | No unresolved markers |

31 account workflow test cases cover persistent profile edits and partial updates,
invalid photo/email rejection, profile isolation, own-order notification/read receipts,
future-status rejection, real staff creation/login/role enforcement, session revocation,
completed-order archives with retained sales/customer history, owner-only stall grants,
verified-email versus contact-email identity, delegate scope/revocation, collection,
concurrent Google identity reuse and migration idempotency. One additional SQL test
verifies canonical offline migration artifact equality and non-destructive statements.

Tests used isolated temporary SQLite. The 39 PostgreSQL cases skipped because no
dedicated test target was configured; production Neon was not used. Existing
Starlette/httpx deprecation warning remains. An initial full-suite tool call timed out
before returning a session; the retried command above completed successfully.
Staff Preparation initially had a stale preview class signature; Gradle sync and
refreshing its dependency preview resolved rendering. APK compilation passed.

Not yet verified: migration 003 on PostgreSQL, hosted feature activation, physical-phone
gallery selection, simultaneous device sessions and complete new role/stall journeys.
No commit/push, production DB mutation, environment change or deployment performed.
See CUSTOMER_STAFF_WORKFLOWS.md for migration, flag and acceptance steps.


## Logo and migration rollout checks — 2026-12-09

- :app:assembleDebug :app:testDebugUnitTest --console=plain: build succeeded;
  5 passed, 0 skipped, 0 failed.
- Gradle sync succeeded. WelcomeScreenPreview and LoginScreenPreview rendered
  with the supplied new artwork. Initial previews needed sync to recognize the
  generated resource; they succeeded after sync.
- backend: .venv/Scripts/python.exe -m pytest tests/test_migration_sql.py tests/test_stalls.py -q:
  24 passed, 1 existing warning in 19.92s, exit 0.
- Three new tests verify canonical SQL/file equality and no destructive statements,
  offline CLI output despite unusable configured URLs (no secret leakage), and
  repeated additive migration with unchanged menu and no seeded stalls.
- The first icon build failed because literal colors were used in drawable-reference
  attributes. Color resources corrected it before the passing build.

The prior full suite remains 162 passed/39 skipped; it was not rerun after these
three new cases. New SQL was not executed against Neon. PostgreSQL migration,
launcher rendering on an actual phone, and hosted registration remain pending
the explicit rollout in ENABLE_TABUAN.md. No production mutation or deployment.



## Combined PR #3 and local feature verification — 2026-12-09

Local main fast-forwarded to 5bf8acc, then preserved local feature work reapplied.
Resolved Android/backend conflicts and fixed the missing Google callback brace.
The unmodified PR #3 Android checkout failed at CanteenGoApp.kt:142; that failure
was reproduced separately before integration and is corrected in the local result.

| Executed check | Actual result |
| --- | --- |
| Android Studio Gradle :app:assembleDebug :app:testDebugUnitTest --console=plain | Build finished successfully; 5 passed, 0 skipped, 0 failed |
| backend: .venv/Scripts/python.exe -m pytest tests -q | 162 passed, 39 skipped, 1 existing warning in 225.66s; exit 0 |
| Google API handler versus pre-integration local version | Identical |
| Conflict-marker and unmerged-index checks | No unresolved conflicts |

PostgreSQL cases skipped because no dedicated test target was configured.
No production database tests/writes, deployment or environment changes performed.
Earlier separate PR review Google tests: 10 passed, 2 skipped, 84 deselected (22.49s).
User has confirmed customer Google login after adding the correct Android OAuth
signing fingerprint; the newly combined APK/Back/stall journeys still need phone
verification. Existing migration 002 and feature activation remain separate rollout
steps. No commit or push performed; safety stash retained.



## Latest Tabuan verification — 2026-12-08

- Full backend: `backend/.venv/Scripts/python.exe -m pytest tests -q`:
  **162 passed, 39 skipped, 1 existing warning in 267.02s**. Exit 0.
- Android Studio Gradle `:app:assembleDebug :app:testDebugUnitTest --console=plain`:
  **Build finished successfully; 5 passed, 0 skipped, 0 failed**.
- Google handler compared exactly with origin/fellrose-api after restoration.
  Android GoogleSignIn.kt was not edited.
- test_stalls.py adds 21 cases: owner registration/roles, duplicate ownership,
  validation/atomic rejection, authorization, per-stall menus, profile/item ownership,
  closed stalls, mixed carts, owner preparation and PIN/cash collection, customer
  history, foreign/canteen operator rejection, stock/price checks, thumbnail rejection,
  and stable Google customer identity/history with mocked Google responses.

Earlier test_merge_security Google expiry/non-object/portal/email-link expectations
were revised to the friend's restored handler contract at the user's request.
Do not claim those superseded server hardening checks remain implemented.
Tokeninfo rejection, audience/issuer/verified-email/subject and existing Google
compatibility are covered without real sign-in tokens.

All new database tests used temporary SQLite files. Dedicated PostgreSQL tests
remain skipped. Production health/OpenAPI reads confirmed the existing service and
Google route only; no authentication request or production write was made.
Phone Google completion, stall photo/gallery behavior, window/keyboard layout,
PostgreSQL migration/concurrency and production activation remain unverified.



Source histories: feature checkpoint 41173e4 plus origin/main bd02a3b.
All database tests use synthetic, isolated SQLite targets; no production writes.

| Current check | Actual result |
| --- | --- |
| backend/.venv/Scripts/python.exe -m pytest tests -q (from backend) | 142 passed, 39 skipped, one existing warning, 228.32s |
| Android Studio Gradle :app:assembleDebug :app:testDebugUnitTest --console=plain | Build finished successfully; 5 passed, 0 skipped, 0 failed |

The 39 skipped cases require TEST_DATABASE_URL for a dedicated PostgreSQL test DB.
No Neon test credential was provided; production was not used as a fallback.
Initial Android merge compilation found an out-of-scope staff callback; corrected
before the final passing build. One earlier backend command timed out at the IDE
tool layer with no retained session; the successful retry above is the evidence.

New test_merge_security.py contributes 18 cases covering: required private HMAC
key; old/future manifest rejection; digest replay under a different ID; immutable
existing catalog prices/stock; stock limit; XML entities; drop-folder traversal;
directory privilege rejection/privacy; invalid Google audience/issuer/expiry/
verification/subject; non-object claims; server portal enforcement; authoritative
admin email linking; and staff-only sold-out inventory visibility.

The classmate's four integration tests pass with explicit synthetic signing keys.
Both Google API tests pass; the admin test was previously nested inside another
function and is now correctly collected at module scope. Existing PIN, payment,
import, archive, scheduler, concurrency and regression cases are included above.

Google network responses are mocked. Actual account-picker, OAuth SHA/client-ID,
production JWT-verifier choice, PostgreSQL paths and phone behavior remain unverified.
Admin Staff/Stalls screens are explicitly local-only previews; no backend CRUD or
human-evaluation completion is claimed. No push, deployment or production migration
was performed.

## Historical verification — 2026-12-07

Branch: feature/secure-imports-pickup-pin. Tests use synthetic records and explicit temporary SQLite files. No production database connection/write was used by test clients. TEST_DATABASE_URL was absent, so PostgreSQL cases skipped. No deployment was performed.

## Executed checks

| Command / check | Actual result |
| --- | --- |
| backend: .venv/Scripts/python.exe -m pytest tests -q | 115 passed, 37 skipped, one existing warning; 197.99s |
| backend: .venv/Scripts/python.exe -m pytest tests/test_worker_cli.py tests/test_source_fixtures.py -q | 3 passed, one existing warning; 4.72s |
| Android Studio Gradle: :app:assembleDebug :app:testDebugUnitTest --console=plain | Build finished successfully; 5 passed, 0 skipped, 0 failed |
| PickupPinPreview | Successfully rendered at 360dp |
| PickupCollectionPreview | Successfully rendered; dialog still requires phone/window/keyboard verification |
| Existing StaffDashboardScreenPreview and OrdersScreenPreview before changes | Successfully rendered |
| Original instructor PDF/Word discovery | No local matching files found |
| QR/barcode/camera scan in app source and build file | No QR implementation, QR dependency or QR-only camera permission found |

The full backend run occurred before the final two worker-CLI cases and one actual-source-fixture case were added. Those three were executed separately afterward. There are 57 new passing integration/security/source/worker cases across these checks; do not describe the full run as 118 passed. Initial runs (93 passed/37 skipped, then 50 focused passes) are superseded by the checks above.

Warning: existing Starlette TestClient/httpx deprecation. Dependencies were not upgraded to address it. One earlier full-suite invocation timed out in the IDE tool layer without a retained shell session; it was not counted, and the retried run passed.

## New meaningful coverage

All cases below passed in the executed SQLite checks. Parametrized boundaries are distinct test cases.

| Scenario | Test evidence |
| --- | --- |
| Additive migration can be rerun without changing stock | test_migration_idempotent_preserves_stock |
| PIN generated securely, stored as hash, payment and collection recorded | test_pin_payment_collection |
| Collected order cannot be redeemed again | test_no_duplicate_collection |
| Cash receipt required before collection | test_cash_required |
| Student cannot redeem an order | test_student_cannot_redeem |
| Other students/staff/admin cannot request an owner's PIN | test_owner_only_pin |
| Expired PIN rejected | test_pin_expiration |
| Five failures persist and lock the PIN | test_attempts_persist_lockout |
| PIN replacement cooldown enforced | test_pin_rotation_cooldown |
| Ordinary status route cannot bypass PIN | test_cannot_bypass_pin |
| Order/report responses exclude PIN/hash | test_pin_never_in_order_or_report |
| External JSON fields normalized into separate staging catalog | test_signed_catalog_mapping |
| Supplier delivery increases stock once; repeated ID skipped | test_supplier_stock_and_duplicate_delivery |
| Changed duplicate delivery rejected | test_supplier_changed_delivery_rejected |
| Valid records commit alongside logged rejected records | test_record_rejection_does_not_discard_valid_rows |
| Modified payload, expired/future timestamp and unknown key rejected | test_signature_failures_no_stock_changes (4 cases) |
| Durable nonce prevents replay | test_nonce_replay_rejected |
| XML DTD/entity, wrong CSV headers, duplicate JSON fields and bad shape rejected | test_invalid_documents (4 cases) |
| Independent counter sales decrement stock and appear in daily reports | test_counter_sales_stock_and_summary |
| Counter sale cannot oversell stock | test_counter_sale_cannot_oversell |
| Completed job not executed twice | test_job_idempotency |
| Failed job backs off and retries without logging raw sensitive input | test_job_failure_backoff_and_retry |
| Committed file recovered/archived without applying twice | test_file_archive_and_crash_recovery |
| Malformed bundle quarantined | test_tampered_file_archived_as_rejected |
| Admin-only import access | test_admin_import_authorization |
| HTTPS adapter accepts signed independent source and refuses HTTP | test_https_independent_catalog_adapter |
| Actual separate provider signs its own JSON; backend stages it | test_provider_to_backend_without_menu_overwrite |
| Conflicting partner price never changes internal menu | test_catalog_conflicting_price_never_changes_menu |
| Concurrent collection succeeds exactly once | test_concurrent_collection_exactly_once |
| Simultaneous last-item sales cannot oversell | test_concurrent_last_stock_import |
| Injected database failure rolls back the whole batch | test_database_failure_rolls_back_whole_batch |
| PIN replacement invalidates previous credential | test_pin_rotation_invalidates_previous |
| PIN unavailable before readiness | test_no_pin_before_ready |
| Empty, short, long, alphabetic and numeric-type PIN inputs rejected | test_invalid_pin_schema (5 cases) |
| Daily mobile sales exclude unpaid/uncollected orders | test_paid_summary_excludes_uncollected |
| Actual upload stream size bounded | test_upload_size_limit |
| Replay rejection produces a durable security event | test_replay_security_event |
| Admin operational routes reject staff/anonymous access | test_report_and_history_role_enforcement |
| Upstream network failures remain explicit | test_catalog_network_failure_explicit |
| Price precision rejected without menu mutation | test_signed_catalog_bad_price_rejected |
| Folder OS lock excludes another processor, releases for recovery | test_folder_exclusive_lock_and_recovery |
| Daily JSON/CSV/XML files generated | test_daily_files_generated_in_three_formats |
| Retry limit persists | test_retry_limit_persists |
| Sandbox refuses URL/production-like SQLite filename | test_sandbox_refuses_database_url |
| Real worker command returns success/failure and generates summaries | test_once_cli_reports_failure_and_generates_summaries (2 cases) |
| Delivered synthetic CSV/XML files import with expected deltas and unchanged prices | test_supplied_synthetic_sources_import_without_overwriting_prices |

Tests live in backend/tests/test_technical.py, test_integration_extended.py, test_worker_cli.py and test_source_fixtures.py. Existing auth/stock/idempotency/holiday/report regression tests also passed.

## Remaining checks and limits

- Run migration and new feature paths against a dedicated PostgreSQL staging database. The current new-feature tests use SQLite; the 37 skipped cases belong to existing PostgreSQL regression coverage.
- Verify provider deployment and real HTTPS synchronization; the local cross-service test uses the actual provider application with an HTTP test transport.
- Choose and configure persistent worker scheduling/archive storage. No Windows task or cloud scheduler was installed.
- Verify Android on a device: owner PIN, expiry/rotation, staff cash/PIN entry, keyboard and small/large text, refresh/relogin capability changes and network interruption.
- Confirm a tested backup/restore process before any approved production migration. New schema has been applied only to temporary test databases.
- Confirm instructor acceptance of the PIN substitution. No QR compliance or human-evaluation result is claimed.

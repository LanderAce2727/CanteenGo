# Customer, staff and stall workflows — 2026-12-10

Implemented locally on main; not committed, pushed, migrated or deployed by this session.
Existing Render/Neon service, credentials, menu, prices and data are preserved.

## Implemented behavior

- Customer Profile and Edit Profile use persistent authenticated data, including an optional compressed photo. Google display name initializes a profile once; later edits are preserved.
- The customer bell opens real order notifications, unread badges, mark-as-read and the corresponding order. Refresh runs about every 15 seconds while foregrounded; background push delivery is not implemented.
- A shared Home / Menu / Cart / Orders / Profile bar remains on signed-in customer pages. Top Back controls were removed from connected pages, including admin. Phone Back and sign-out remain available.
- Admin Staff creates real role=staff accounts and edits metadata/active status. Removing staff disables sign-in and revokes sessions while preserving history.
- Staff sign-in opens an orders-only preparation page. Staff can prepare canteen orders and complete pickup using the existing PIN plus cash confirmation.
- Admin Delete archives completed orders from the admin list. Customer history, payment records, sales reports and audit history remain intact. Active orders cannot be deleted.
- Tabuan opens an owner's management page automatically. Other customers browse stalls. Explicit delegates manage only assigned stalls; owners alone grant/revoke access.
- Stall access accepts an existing customer username or verified Google email. Typed profile contact email is not identity verification. Email recipients must sign in with Google once after activation, or use their username shown in Profile.
- Global admin status alone does not grant management of someone else's stall. Admin's stall directory is read-only. Delegates remain customers.

An existing account named "staff" may have admin role because that was explicitly provisioned earlier. Create a new account through Admin > Staff for the staff-only role; existing roles were not silently changed.

## Rollout on the existing services

1. Review/publish source only when authorized. Pushing may trigger Render if automatic deployment is enabled.
2. First validate on a separate Neon test branch. Select the correct branch/database in SQL Editor; keep a recovery branch/backup before production changes.
3. Run the entire backend/migrations/enable_account_workflows_postgres.sql file on that test branch. It includes idempotent additive migrations 001, 002 and new 003_accounts_workflows in one transaction. It does not overwrite menu/prices/inventory.
4. Exercise the flows against that isolated target. Dedicated PostgreSQL execution was not performed in this session.
5. When ready for production, manually apply the reviewed same SQL to the existing production database. Do not recreate/reset Neon or change DATABASE_URL to the backup branch.
6. In the existing Render service > Environment, preserve all settings and add CANTEENGO_ACCOUNTS=1. Keep CANTEENGO_TECHNICAL_FEATURES=1 and CANTEENGO_STALLS=1. Publish the new code and apply migration 003 before enabling the new flag.
7. Deploy the reviewed commit on that same service. Root backend, build pip install -r requirements.txt, and the existing uvicorn start command remain unchanged. No new service or dependency is needed.
8. Check /api/health for accounts=true, tabuan=true and secure_pickup=true. Sign out/in in the updated APK to reload capabilities.
9. Install app/build/outputs/apk/debug/app-debug.apk. Building does not launch BlueStacks.

The user reported earlier migrations 001/002 and technical/stall activation succeeded.
This does not establish that migration 003 or the new account flag is active.
Startup checks required schema versions and never migrates production automatically.

## Acceptance checks after rollout

Use customer A, customer B, admin and newly created staff on separate sessions/devices.
Confirm Profile details/photo survive sign-out/in and A cannot see B's notifications.
Place a canteen order, prepare as staff, see the customer's unread status change, and
collect once with valid PIN/cash. Verify expiry, incorrect PIN and duplicate collection.
Check all five customer tabs retain navigation and phone Back cannot expose Login.
Create staff as admin, sign in, then deactivate/remove and confirm old sessions fail.
Archive a completed order; confirm customer history and sales reports retain it.
Create a stall as A; Tabuan should open management. B must be denied until A grants
B's username/verified Google email. B can manage that stall but cannot grant members.
Revoke B and confirm management requests fail. Check photo selection and long names
on a physical phone.

## Implementation and migration

Android: data/AccountModels.kt, CanteenApi.kt, Stall.kt; ui/CanteenViewModel.kt,
CanteenGoApp.kt, components/CustomerNavigation.kt; Profile/EditProfile/Notifications,
AdminStaff/AdminOrders/StaffPreparation/StallManagement and connected screens.
Backend: canteengo/accounts.py, account_migration.py, app.py, stalls.py, pickup.py,
migrations.py and sandbox.py. Tests: test_accounts.py, test_migration_sql.py and
the existing regression suite.

New tables: customer_profiles, customer_profile_images, verified_customer_emails,
staff_accounts, stall_members, order_events, notification_reads and
admin_order_archives. No base table is dropped/reset.

R7/R8/R11/R12/R15/R16/R17 gain API wiring, validation, authorization, transactional
events and tests. Production PostgreSQL/phone verification remains pending.
QR-to-PIN instructor-approved substitution remains pending confirmation.
See TECHNICAL_TEST_RESULTS.md for actual executed results.

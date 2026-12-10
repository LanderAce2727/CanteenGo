"""Rollout SQL is explicit/offline and matches the additive migration definitions."""
import os
from pathlib import Path
import subprocess
import sys
from canteengo.database import initialize, connect
from canteengo.migrations import migrate, postgres_sql
from canteengo.stalls import migrate_stalls


def test_neon_script_matches_canonical_migrations():
    script = Path(__file__).resolve().parents[1] / "migrations" / "enable_tabuan_postgres.sql"
    sql = script.read_text(encoding="utf-8")
    assert sql == postgres_sql(tabuan=True)
    assert sql.count("BEGIN;") == sql.count("COMMIT;") == 1
    assert "001_integrations_pickup" in sql and "002_tabuan_stalls" in sql
    assert "LOCK TABLE orders, foods" in sql
    for destructive in ("DROP ", "TRUNCATE ", "DELETE ", "UPDATE "):
        assert destructive not in sql.upper()


def test_print_sql_never_connects_or_exposes_configured_url():
    environment = os.environ.copy()
    environment["DATABASE_URL"] = "postgresql://secret:private@invalid.invalid/never-connect"
    environment["TEST_DATABASE_URL"] = environment["DATABASE_URL"]
    result = subprocess.run(
        [sys.executable, "-m", "canteengo.migrations", "--print-postgres-sql", "--tabuan"],
        cwd=Path(__file__).resolve().parents[1], env=environment,
        capture_output=True, text=True, timeout=20,
    )
    assert result.returncode == 0, result.stderr
    assert result.stdout == postgres_sql(tabuan=True)
    assert "private" not in result.stdout + result.stderr
    assert "invalid.invalid" not in result.stdout + result.stderr


def test_account_workflow_sql_matches_offline_definitions():
    script = Path(__file__).resolve().parents[1] / "migrations" / "enable_account_workflows_postgres.sql"
    sql = script.read_text(encoding="utf-8")
    assert sql == postgres_sql(accounts=True)
    assert "003_accounts_workflows" in sql
    assert sql.count("BEGIN;") == sql.count("COMMIT;") == 1
    for destructive in ("DROP ", "TRUNCATE ", "DELETE ", "UPDATE "):
        assert destructive not in sql.upper()


def test_additive_migrations_rerun_preserve_existing_menu(tmp_path):
    path = tmp_path / "isolated.sqlite3"
    initialize(path)
    with connect(path) as db:
        before = [dict(row) for row in db.execute("SELECT * FROM foods ORDER BY id")]
    for _ in range(2):
        migrate(path)
        migrate_stalls(path)
    with connect(path) as db:
        after = [dict(row) for row in db.execute("SELECT * FROM foods ORDER BY id")]
        versions = [row["version"] for row in db.execute("SELECT version FROM technical_migrations ORDER BY version")]
        assert db.execute("SELECT COUNT(*) AS n FROM stalls").fetchone()["n"] == 0
    assert after == before
    assert versions == ["001_integrations_pickup", "002_tabuan_stalls"]

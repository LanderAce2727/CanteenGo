"""Execute the real worker CLI using only temporary isolated SQLite data."""
import os
from pathlib import Path
import subprocess
import sys
import pytest
from canteengo.database import initialize, connect
from canteengo.migrations import migrate

@pytest.mark.parametrize("valid_inbox", [True, False])
def test_once_cli_reports_failure_and_generates_summaries(tmp_path, valid_inbox):
    path = tmp_path / "development.sqlite3"
    initialize(path)
    migrate(path)
    inbox = tmp_path / "inbox"
    if valid_inbox:
        inbox.mkdir()
    reports = tmp_path / "reports"
    environment = os.environ.copy()
    for key in ("DATABASE_URL", "TEST_DATABASE_URL", "CANTEENGO_CATALOG_URL", "CANTEENGO_TECHNICAL_FEATURES"):
        environment.pop(key, None)
    environment["CANTEENGO_IMPORT_KEYS"] = "{}"
    result = subprocess.run([sys.executable, "-m", "canteengo.automation", "--sqlite", str(path),
                             "--inbox", str(inbox), "--reports", str(reports), "--once"],
                            cwd=Path(__file__).resolve().parents[1], env=environment,
                            capture_output=True, timeout=30)
    assert result.returncode == (0 if valid_inbox else 1)
    assert len(list(reports.glob("daily-*"))) == 3
    with connect(path) as db:
        statuses = {row["status"] for row in db.execute("SELECT * FROM job_events")}
    assert "COMPLETED" in statuses
    assert ("FAILED" in statuses) != valid_inbox

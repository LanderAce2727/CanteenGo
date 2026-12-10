"""Explicit local SQLite sandbox factory. Never reads DATABASE_URL for its target."""
import argparse
import getpass
import os
from pathlib import Path
from .database import initialize, connect
from .migrations import migrate
from .schemas import RegistrationCredentials
from .security import password_hash

def local_path(value):
    if not value or "://" in str(value):
        raise ValueError("Provide an explicit local SQLite file, not a database URL")
    path = Path(value).resolve()
    # Restrict the helper to a named development database to avoid accidental production paths.
    if path.name != "development.sqlite3":
        raise ValueError("Sandbox database filename must be development.sqlite3")
    return str(path)

def create_dev_app():
    from .app import create_app
    target = local_path(os.environ.get("CANTEENGO_DEV_DB"))
    return create_app(target, technical_features=True, stalls_enabled=True, account_features=True)

def main():
    parser = argparse.ArgumentParser(description="Initialize an isolated local sandbox or create its test users")
    parser.add_argument("--database", required=True)
    parser.add_argument("operation", choices=["init", "create-user"])
    parser.add_argument("--username")
    parser.add_argument("--role", choices=["student", "staff", "admin"], default="student")
    args = parser.parse_args()
    try:
        target = local_path(args.database)
    except ValueError as error:
        parser.error(str(error))
    if args.operation == "init":
        initialize(target)
        migrate(target)
        from .stalls import migrate_stalls
        migrate_stalls(target)
        from .account_migration import migrate_accounts
        migrate_accounts(target)
        print("Local development database ready")
        return
    if not Path(target).is_file() or not args.username:
        parser.error("Initialize the sandbox and provide --username first")
    password = getpass.getpass("New test password: ")
    if password != getpass.getpass("Repeat test password: "):
        parser.error("Passwords do not match")
    try:
        credentials = RegistrationCredentials(username=args.username, password=password)
    except ValueError:
        parser.error("Use a valid lowercase username and a password with at least 8 characters, a letter and a number")
    with connect(target) as db:
        db.execute("INSERT INTO users(username,password_hash,role) VALUES (?,?,?)",
                   (credentials.username, password_hash(credentials.password), args.role))
    print("Local test account created")

if __name__ == "__main__":
    main()

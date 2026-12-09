"""Local administrator and data integration CLI tool."""
import argparse
from getpass import getpass
import json
import os
from pathlib import Path
import time
from pydantic import ValidationError
from .app import app
from .database import connect, initialize, INTEGRITY_ERRORS
from .integration import (
    run_drop_folder_pipeline,
    generate_daily_summary,
    compute_sha256,
    sign_manifest,
    sync_student_directory_api,
)
from .schemas import RegistrationCredentials
from .security import password_hash


def main():
    parser = argparse.ArgumentParser(description="CanteenGo admin & data integration CLI")
    sub = parser.add_subparsers(dest="command", required=True)

    user_cmd = sub.add_parser("create-user", help="Create a CanteenGo account")
    user_cmd.add_argument("--username", required=True)
    user_cmd.add_argument("--role", required=True, choices=["student", "staff", "admin"])

    imp_cmd = sub.add_parser("run-import", help="Process signed CSV/XML files in drop_folder")
    imp_cmd.add_argument("--drop-dir", default="drop_folder")
    imp_cmd.add_argument("--database", required=True, help="Explicit isolated database target")

    summary_cmd = sub.add_parser("daily-summary", help="Print 24-hour import exception and low-stock summary")
    summary_cmd.add_argument("--database", required=True, help="Explicit isolated database target")

    sign_cmd = sub.add_parser("sign-file", help="Generate a signed .manifest.json for a CSV/XML file")
    sign_cmd.add_argument("--file", required=True)
    sign_cmd.add_argument("--type", required=True, choices=["csv_inventory", "xml_catalog"])
    sign_cmd.add_argument("--manifest-id", required=True)

    sync_cmd = sub.add_parser("sync-students", help="Sync active students from external JSON directory API")
    sync_cmd.add_argument("--url", default=os.getenv("STUDENT_DIRECTORY_URL"))
    sync_cmd.add_argument("--database", required=True, help="Explicit isolated database target")

    link_cmd = sub.add_parser("link-google", help="Link a staff/admin account to a Google email")
    link_cmd.add_argument("--username", required=True)
    link_cmd.add_argument("--email", required=True)

    args = parser.parse_args()
    path = getattr(args, "database", None) or app.state.db_path
    # Signing a local file must never initialize the configured cloud database.
    if args.command != "sign-file":
        initialize(path)

    if args.command == "create-user":
        password = getpass("Password (8+ characters, letters and numbers): ")
        if password != getpass("Confirm password: "):
            parser.error("Passwords do not match")
        try:
            credentials = RegistrationCredentials(username=args.username, password=password)
        except ValidationError:
            parser.error("Use a valid username and an 8–128 character password with letters and numbers")
        try:
            with connect(path) as db:
                db.execute("INSERT INTO users(username,password_hash,role) VALUES (?,?,?)",
                           (credentials.username, password_hash(credentials.password), args.role))
        except INTEGRITY_ERRORS:
            parser.error("Username already exists")
        print(f"Created {args.role} account: {credentials.username}")

    elif args.command == "run-import":
        results = run_drop_folder_pipeline(path, Path(args.drop_dir))
        print(json.dumps({"processed": len(results), "results": results}, indent=2))

    elif args.command == "daily-summary":
        print(json.dumps(generate_daily_summary(path), indent=2))

    elif args.command == "sign-file":
        target = Path(args.file)
        if not target.is_file():
            parser.error(f"File not found: {target}")
        with target.open("rb") as source:
            raw = source.read(1048577)
        if len(raw) > 1048576:
            parser.error("File exceeds the 1 MiB import limit")
        fhash = compute_sha256(raw)
        ts = int(time.time())
        sig = sign_manifest(args.manifest_id, target.name, args.type, fhash, ts)
        manifest = {
            "manifest_id": args.manifest_id,
            "source_file": target.name,
            "source_type": args.type,
            "file_hash": fhash,
            "timestamp": ts,
            "signature": sig,
        }
        out = target.with_name(target.stem + ".manifest.json")
        out.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
        print(f"Signed manifest written to {out}")

    elif args.command == "sync-students":
        if not args.url:
            parser.error("Provide --url or STUDENT_DIRECTORY_URL")
        result = sync_student_directory_api(path, args.url)
        print(json.dumps(result, indent=2))

    elif args.command == "link-google":
        email = args.email.strip().lower()
        if "@" not in email:
            parser.error("Enter a valid email address")
        with connect(path) as db:
            changed = db.execute(
                "UPDATE users SET google_email=?, google_sub=NULL WHERE username=? AND role IN ('staff','admin')",
                 (email, args.username.strip())).rowcount
        if changed != 1:
            parser.error("No staff or admin account with that username")
        print(f"Linked {args.username} to {email}. Sign in once from Admin Login with Google to finish.")


if __name__ == "__main__":
    main()

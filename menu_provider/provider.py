"""Independent read-only catalog service with its own JSON source, no CanteenGo DB access."""
import base64
import hashlib
import hmac
import json
import os
from pathlib import Path
import secrets
import time
from fastapi import FastAPI, HTTPException, Response

def create_app(catalog_path=None, signing_key=None):
    app = FastAPI(title="Campus Menu Provider", version="1.0.0")
    catalog = Path(catalog_path or Path(__file__).with_name("catalog.json"))

    @app.get("/health")
    def health():
        return {"status": "ok", "service": "independent-menu-provider"}

    @app.get("/catalog")
    def get_catalog(response: Response):
        key = signing_key if signing_key is not None else os.environ.get("CATALOG_SIGNING_KEY", "").encode()
        if len(key) < 32:
            raise HTTPException(503, "Catalog signing is not configured")
        try:
            payload = catalog.read_bytes()
            document = json.loads(payload)
            if not isinstance(document, dict) or not isinstance(document.get("items"), list):
                raise ValueError()
        except (OSError, ValueError):
            raise HTTPException(503, "Catalog storage is unavailable")
        timestamp = int(time.time())
        nonce = secrets.token_hex(16)
        digest = hashlib.sha256(payload).hexdigest()
        message = f"campus_catalog\ncatalog_json\n{timestamp}\n{nonce}\n{digest}".encode()
        response.headers["Cache-Control"] = "no-store"
        return {"source": "campus_catalog", "kind": "catalog_json", "timestamp": timestamp, "nonce": nonce,
                "payload_base64": base64.b64encode(payload).decode(),
                "signature": hmac.new(key, message, hashlib.sha256).hexdigest()}
    return app

app = create_app()

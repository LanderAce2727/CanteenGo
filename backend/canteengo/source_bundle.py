"""Sign a trusted source file for isolated development; secrets come from environment."""
import argparse
import base64
import os
from pathlib import Path
import secrets
import time
from .imports import SignedImport, signature, MAX_BYTES, records

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True)
    parser.add_argument("--kind", choices=["supplier_csv", "counter_xml"], required=True)
    parser.add_argument("--input", required=True)
    parser.add_argument("--output", required=True)
    parser.add_argument("--key-env", required=True)
    args = parser.parse_args()
    key = os.environ.get(args.key_env, "").encode()
    if len(key) < 32:
        parser.error("Signing key must contain at least 32 bytes")
    with Path(args.input).open("rb") as source:
        payload = source.read(MAX_BYTES + 1)
    if len(payload) > MAX_BYTES:
        parser.error("Source is too large")
    records(args.kind, payload)
    timestamp = int(time.time())
    nonce = secrets.token_hex(16)
    envelope = SignedImport(source=args.source, kind=args.kind, timestamp=timestamp, nonce=nonce,
                            payload_base64=base64.b64encode(payload).decode(),
                            signature=signature(key, args.source, args.kind, timestamp, nonce, payload))
    destination = Path(args.output)
    destination.parent.mkdir(parents=True, exist_ok=True)
    # Exclusive creation prevents overwriting a previously prepared delivery.
    with destination.open("x", encoding="utf-8") as output:
        output.write(envelope.model_dump_json())
    print("Signed bundle created; import within five minutes")

if __name__ == "__main__":
    main()

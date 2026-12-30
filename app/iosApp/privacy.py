"""Emit the manifest for this build without changing the tracked source."""

import os
import plistlib
from pathlib import Path


def write_manifest(destination, account):
    source = Path(__file__).with_name("PrivacyInfo.xcprivacy")
    manifest = plistlib.loads(source.read_bytes())
    if not account:
        manifest["NSPrivacyCollectedDataTypes"] = []
    destination.mkdir(parents=True, exist_ok=True)
    (destination / source.name).write_bytes(plistlib.dumps(manifest))


if __name__ == "__main__":
    write_manifest(Path(os.environ["DERIVED_FILE_DIR"]), bool(os.environ.get("GOOGLE_WEB_CLIENT_ID")))

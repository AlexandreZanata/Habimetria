"""Generate the bundle metadata from the services configured for this build."""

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


def write_metadata(destination, settings):
    drive = bool(settings.get("GOOGLE_IOS_CLIENT_ID"))
    account = bool(settings.get("GOOGLE_WEB_CLIENT_ID"))
    write_manifest(destination, account)
    info = plistlib.loads(Path(__file__).with_name("Info.plist").read_bytes())
    if not account:
        del info["GIDServerClientID"], info["HabimetriaAccountOrigin"]
    if not drive:
        del info["GIDClientID"], info["CFBundleURLTypes"]
        del info["UIBackgroundModes"], info["BGTaskSchedulerPermittedIdentifiers"]
    if not settings.get("HABIMETRIA_PRIVACY_POLICY_URL"):
        del info["HabimetriaPrivacyPolicyURL"]
    (destination / "Habimetria-Info.plist").write_bytes(plistlib.dumps(info))


if __name__ == "__main__":
    write_metadata(Path(os.environ["DERIVED_FILE_DIR"]), os.environ)

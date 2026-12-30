"""Launch the built app on fresh simulators, never an existing user's device."""

import json
import os
import plistlib
import subprocess
import time
from pathlib import Path

TESTS = Path(__file__).resolve().parent
BUILD = TESTS.parent / 'build'
APP = BUILD / 'DerivedData/Build/Products/Debug-iphonesimulator/Habimetria.app'
FRAMES = BUILD / 'launch'
CHECK = BUILD / 'check-appearance'


def sim(*args):
    # Initial runtime setup on a cold macOS runner can take several minutes.
    timeout = 540 if args[0] == 'bootstatus' else 240
    return subprocess.check_output(['xcrun', 'simctl', *args], text=True, timeout=timeout).strip()


def new_device(family):
    devices = json.loads(sim('list', 'devices', 'available', '--json'))['devices']
    ios = [key for key in devices if '.iOS-' in key]
    for runtime in sorted(ios, key=lambda key: tuple(map(int, key.split('.iOS-')[1].split('-'))), reverse=True):
        for model in devices[runtime]:
            if model['name'].startswith(family):
                print('Creating', model['name'], runtime, flush=True)
                return sim('create', f'Habimetria-{family}', model['deviceTypeIdentifier'], runtime)
    raise RuntimeError(f'Missing {family} simulator runtime')


def exercise(family, udid):
    bundle = plistlib.loads((APP / 'Info.plist').read_bytes())['CFBundleIdentifier']
    sim('bootstatus', udid, '-b')
    sim('install', udid, APP)
    root = Path(sim('get_app_container', udid, bundle, 'data')) / 'Documents/vault/vault'
    preference = root / 'theme.json'

    def launch():
        result = sim('launch', udid, bundle)
        return int(result.rsplit(':', 1)[1])

    def screen(name, pid, expected):
        path = FRAMES / f'{family}-{name}.png'
        deadline = time.monotonic() + 30
        time.sleep(6)
        while True:
            sim('io', udid, 'screenshot', path)
            os.kill(pid, 0)  # The original process must still be alive.
            if (root / 'vault.db').stat().st_size == 0:
                raise RuntimeError('Local database did not open')
            result = subprocess.run([CHECK, path, expected], timeout=15)
            if result.returncode == 0:
                return
            # simctl may return before the running app receives the style change.
            # Only wait for that transition. Never relaunch or reapply the style.
            if result.returncode != 1 or name != 'system-light' or time.monotonic() >= deadline:
                raise RuntimeError(f'Expected {expected} home screen in {path.name}')
            time.sleep(2)

    sim('ui', udid, 'appearance', 'dark')
    screen('first', launch(), 'light')
    sim('terminate', udid, bundle)
    # Supply the exact preference file written by ThemePreference.save on
    # this disposable installation. Keep the UI interaction gate manual.
    preference.write_text(json.dumps({'mode': 'system'}))
    pid = launch()
    screen('system-dark', pid, 'dark')
    sim('ui', udid, 'appearance', 'light')
    screen('system-light', pid, 'light')
    sim('terminate', udid, bundle)
    preference.write_text(json.dumps({'mode': 'dark'}))
    screen('dark', launch(), 'dark')


if __name__ == '__main__':
    FRAMES.mkdir(parents=True, exist_ok=True)
    subprocess.run(['xcrun', 'swiftc', TESTS / 'Appearance.swift', '-o', CHECK], check=True)
    for family in ('iPhone', 'iPad'):
        device = new_device(family)
        try:
            exercise(family, device)
        finally:
            sim('delete', device)

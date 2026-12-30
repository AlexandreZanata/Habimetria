"""Check host inputs, optional accounts and release choices without Xcode."""

import json
import plistlib
import re
import struct
import subprocess
import tempfile
import unittest

from privacy import write_metadata
from pathlib import Path
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parent
PROJECT = ROOT / 'Habimetria.xcodeproj'
APP = ROOT.parent / 'composeApp'
IOS = '123-ios.apps.googleusercontent.com'
WEB = '123-web.apps.googleusercontent.com'


class HostContract(unittest.TestCase):
    def test_launch(self):
        info = plistlib.loads((ROOT / 'Info.plist').read_bytes())
        self.assertTrue(info['CADisableMinimumFrameDurationOnPhone'])
        self.assertEqual(info['UILaunchScreen']['UIColorName'], 'Marfim')
        self.assertNotIn('UIUserInterfaceStyle', info)
        self.assertFalse(info.get('NSAppTransportSecurity', {}).get('NSAllowsArbitraryLoads'))
        self.assertEqual(info['HabimetriaPrivacyPolicyURL'], '$(HABIMETRIA_PRIVACY_POLICY_URL)')
        self.assertTrue(info['NSCameraUsageDescription'])
        self.assertTrue(info['NSLocationWhenInUseUsageDescription'])
        self.assertNotIn('NSLocationAlwaysAndWhenInUseUsageDescription', info)
        self.assertEqual(info['UIBackgroundModes'], ['processing'])
        self.assertEqual(info['BGTaskSchedulerPermittedIdentifiers'], ['$(PRODUCT_BUNDLE_IDENTIFIER).drive-upload'])
        self.assertEqual(info['CFBundleURLTypes'][0]['CFBundleURLSchemes'], ['$(GOOGLE_REVERSED_CLIENT_ID)'])
        self.assertEqual(info['GIDClientID'], '$(GOOGLE_IOS_CLIENT_ID)')
        self.assertEqual(info['GIDServerClientID'], '$(GOOGLE_WEB_CLIENT_ID)')
        self.assertFalse(plistlib.loads((ROOT / 'PrivacyInfo.xcprivacy').read_bytes())['NSPrivacyTracking'])

    def test_project(self):
        project = (PROJECT / 'project.pbxproj').read_text()
        scheme = ElementTree.parse(PROJECT / 'xcshareddata/xcschemes/Habimetria.xcscheme')
        for ref in scheme.iter('BuildableReference'):
            self.assertIn(ref.attrib['BlueprintIdentifier'] + ' = {', project)
        for path in [*ROOT.glob('*.swift'), *ROOT.glob('Background/*.swift')]:
            self.assertIn(f'path = "{path.relative_to(ROOT)}"', project)
        for name in ['Assets.xcassets', 'PrivacyInfo.xcprivacy']:
            self.assertIn(name, project.split('isa = PBXResourcesBuildPhase;')[1])
        settings = (ROOT / 'Config.xcconfig').read_text()
        gradle = (APP / 'build.gradle.kts').read_text()
        for prop, key in [('versionName', 'MARKETING_VERSION'), ('applicationId', 'PRODUCT_BUNDLE_IDENTIFIER')]:
            android = re.search(r'buildValue\("vault\.' + prop + r'", "([^"]+)"', gradle).group(1)
            self.assertIn(f'{key} = {android}\n', settings)
        self.assertIn('baseName = "HabimetriaKit"', gradle)
        self.assertIn('-framework HabimetriaKit', settings)
        self.assertIn('INFOPLIST_FILE = $(DERIVED_FILE_DIR)/Habimetria-Info.plist', settings)
        self.assertIn('"$(DERIVED_FILE_DIR)/Habimetria-Info.plist"', project)
        self.assertIn(':composeApp:embedAndSignAppleFrameworkForXcode', (ROOT / 'build_framework.sh').read_text())

    def test_capabilities_and_disclosures_follow_the_build(self):
        with tempfile.TemporaryDirectory() as folder:
            dest = Path(folder)
            for ios, web in [(IOS, WEB), ('', ''), (IOS, ''), ('', '')]:
                policy = 'https://example.org/privacy/' if ios else ''
                write_metadata(dest, dict(GOOGLE_IOS_CLIENT_ID=ios, GOOGLE_WEB_CLIENT_ID=web,
                                          HABIMETRIA_PRIVACY_POLICY_URL=policy))
                info = plistlib.loads((dest / 'Habimetria-Info.plist').read_bytes())
                for key in ['GIDClientID', 'CFBundleURLTypes', 'UIBackgroundModes',
                            'BGTaskSchedulerPermittedIdentifiers']:
                    self.assertEqual(bool(ios), key in info)
                for key in ['GIDServerClientID', 'HabimetriaAccountOrigin']:
                    self.assertEqual(bool(web), key in info)
                self.assertEqual(bool(policy), 'HabimetriaPrivacyPolicyURL' in info)
                self.assertIn('NSCameraUsageDescription', info)
                manifest = plistlib.loads((dest / 'PrivacyInfo.xcprivacy').read_bytes())
                self.assertEqual(bool(web), bool(manifest['NSPrivacyCollectedDataTypes']))
                self.assertTrue(manifest['NSPrivacyAccessedAPITypes'])

    def test_icon(self):
        folder = ROOT / 'Assets.xcassets/AppIcon.appiconset'
        name = json.loads((folder / 'Contents.json').read_text())['images'][0]['filename']
        header = (folder / name).read_bytes()[:26]
        self.assertEqual(struct.unpack('>IIBB', header[16:]), (1024, 1024, 8, 2))

    def test_build_choices(self):
        def accepted(ios='', web='', scheme=None, action='build', policy=''):
            if scheme is None:
                scheme = 'com.googleusercontent.apps.123-ios' if ios else ''
            result = subprocess.run(['/bin/bash', str(ROOT / 'build_framework.sh')], capture_output=True, env={
                'SRCROOT': str(ROOT), 'ACTION': action, 'OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED': 'YES',
                'GOOGLE_IOS_CLIENT_ID': ios, 'GOOGLE_WEB_CLIENT_ID': web, 'GOOGLE_REVERSED_CLIENT_ID': scheme,
                'HABIMETRIA_ACCOUNT_ORIGIN': 'https://habimetria.comerc.app.br', 'HABIMETRIA_PRIVACY_POLICY_URL': policy,
            })
            return result.returncode == 0
        self.assertTrue(accepted())
        self.assertTrue(accepted(IOS))
        self.assertTrue(accepted(IOS, WEB, action='install'))
        self.assertFalse(accepted(IOS, WEB, 'wrong'))
        self.assertFalse(accepted(web=WEB))
        self.assertFalse(accepted(IOS, IOS))
        self.assertFalse(accepted(scheme='com.googleusercontent.apps.123-ios'))
        self.assertTrue(accepted(action='install'))
        self.assertTrue(accepted(action='install', policy='https://example.org/privacy/'))
        self.assertFalse(accepted(action='install', policy='http://example.org/privacy/'))


if __name__ == '__main__':
    unittest.main()

# Upload Key — Signing What Goes to the Store

Part of the [toolchain](toolchain.md).

Google Play App Signing keeps the key that signs what users install. The owner
keeps only the *upload* key, which proves that a bundle comes from them.

Create it once, outside the repository, on a trusted computer:

```bash
mkdir -p ~/habimetria-keys && chmod 700 ~/habimetria-keys
keytool -genkeypair -keystore ~/habimetria-keys/upload.p12 -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Habimetria"
```

`keytool` asks for one password; PKCS12 uses it for the store and the key. The
`-dname` text is public in every signed file, so keep personal data out of it.

Store it in two places that do not fail together: the `.p12` file in an
encrypted backup off this computer, and the password in a password manager.
Never send either by e-mail or chat, and never commit them: this repository is
public. `*.jks`, `*.keystore`, `*.p12`, `*.pfx` and `keystore.properties` are
ignored, and `make secrets` fails if one is tracked. A lost upload key can be
replaced through Play Console support; a leaked one must be replaced at once.

Configure it with environment variables:

```bash
export HABIMETRIA_KEYSTORE_FILE=$HOME/habimetria-keys/upload.p12
export HABIMETRIA_KEY_ALIAS=upload
read -rs HABIMETRIA_KEYSTORE_PASSWORD && export HABIMETRIA_KEYSTORE_PASSWORD
export HABIMETRIA_KEY_PASSWORD=$HABIMETRIA_KEYSTORE_PASSWORD
```

or with `vault.signing.storeFile`, `vault.signing.storePassword`,
`vault.signing.keyAlias` and `vault.signing.keyPassword` in the owner's
`~/.gradle/gradle.properties`, never in the one of this repository. The
environment wins. Use an absolute path. CI has no key and publishes nothing.

Then build with the complete command of the
[optional account](toolchain.md#optional-account). While a key is configured, every
bundle without the policy address or the account stops, also the one of
`make verify-release`, which takes the same `ARGS`.

Check a signed file before uploading:

```bash
jarsigner -verify app/composeApp/build/outputs/bundle/release/composeApp-release.aab
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --print-certs \
  app/composeApp/build/outputs/apk/release/composeApp-release.apk
```

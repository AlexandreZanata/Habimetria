#!/bin/bash
set -eu
cd "$SRCROOT/.."
ios=${GOOGLE_IOS_CLIENT_ID:-}
web=${GOOGLE_WEB_CLIENT_ID:-}
client_id='^[0-9]+-[a-z0-9]+\.apps\.googleusercontent\.com$'
origin='^https://[a-z0-9][a-z0-9.-]*[a-z0-9](:[0-9]{1,5})?$'
fail() { echo "error: $*" >&2; exit 1; }

if [[ -n "$ios" ]]; then
    [[ "$ios" =~ $client_id ]] || fail "Invalid Google iOS client ID"
    [[ "${GOOGLE_REVERSED_CLIENT_ID:-}" == "com.googleusercontent.apps.${ios%%.*}" ]] ||
        fail "Incorrect iOS redirect scheme"
elif [[ -n "${GOOGLE_REVERSED_CLIENT_ID:-}" ]]; then
    fail "A Google redirect requires an iOS client ID"
fi
if [[ -n "$web" ]]; then
    [[ -n "$ios" && "$web" =~ $client_id && "$web" != "$ios" ]] || fail "Expected distinct iOS and Web client IDs"
    [[ "$HABIMETRIA_ACCOUNT_ORIGIN" =~ $origin ]] || fail "Invalid account origin"
fi
policy=${HABIMETRIA_PRIVACY_POLICY_URL:-}
if [[ -n "$policy" ]]; then
    [[ "$policy" =~ ^https://[a-z0-9][a-z0-9.-]*[a-z0-9]/[a-zA-Z0-9._/-]*$ ]] || fail "Invalid privacy policy URL"
elif [[ "$ACTION" == install ]]; then
    echo "warning: Set HABIMETRIA_PRIVACY_POLICY_URL to the published iOS policy before App Store distribution."
fi
if [[ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-NO}" != YES ]]; then
    ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
fi

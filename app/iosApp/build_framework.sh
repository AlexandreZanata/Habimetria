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
    [[ "$GOOGLE_REVERSED_CLIENT_ID" == "com.googleusercontent.apps.${ios%%.*}" ]] ||
        fail "Incorrect iOS redirect scheme"
fi
if [[ -n "$web" ]]; then
    [[ -n "$ios" && "$web" =~ $client_id && "$web" != "$ios" ]] || fail "Expected distinct iOS and Web client IDs"
    [[ "$HABIMETRIA_ACCOUNT_ORIGIN" =~ $origin ]] || fail "Invalid account origin"
fi
if [[ "$ACTION" == install && -z "$web" && "${ALLOW_LOCAL_ARCHIVE:-NO}" != YES ]]; then
    fail "Archive requires Google client IDs. To archive without the optional account set ALLOW_LOCAL_ARCHIVE=YES."
fi
if [[ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-NO}" != YES ]]; then
    ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
fi

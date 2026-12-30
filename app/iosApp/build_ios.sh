#!/bin/bash
# Assemble a Simulator app, an unsigned device build or a distribution archive.
set -euo pipefail
cd "$(dirname "$0")"
out="$PWD/build"
args=(-project Habimetria.xcodeproj -scheme Habimetria -derivedDataPath "$out/DerivedData")
case "${1:-simulator}" in
    simulator)
        xcodebuild "${args[@]}" -configuration Debug -destination 'generic/platform=iOS Simulator' \
            ARCHS=arm64 ONLY_ACTIVE_ARCH=YES CODE_SIGNING_ALLOWED=NO build
        app="$out/DerivedData/Build/Products/Debug-iphonesimulator/Habimetria.app"
        test -x "$app/Habimetria"
        test -s "$app/PrivacyInfo.xcprivacy"
        test -s "$app/Assets.car"
        test -n "$(find "$app" -name manrope_regular.ttf -print -quit)"
        test -n "$(find "$app" -name licenses.txt -print -quit)"
        ditto -c -k --keepParent "$app" "$out/Habimetria-Simulator-arm64.zip"
        ;;
    device)
        xcodebuild "${args[@]}" -configuration Release -destination 'generic/platform=iOS' \
            CODE_SIGNING_ALLOWED=NO build
        ;;
    archive)
        shift
        xcodebuild "${args[@]}" -configuration Release -destination 'generic/platform=iOS' \
            -archivePath "$out/Habimetria.xcarchive" "$@" archive
        ;;
    *) echo "Usage: $0 simulator|device|archive" >&2; exit 2 ;;
esac

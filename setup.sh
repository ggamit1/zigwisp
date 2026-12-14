#!/bin/sh
# Build the debug APK and check the project with the repository's Gradle wrapper.
set -eu
cd "$(dirname "$0")"

case "$*" in
    ""|--offline) ;;
    -h|--help) echo "Usage: ./setup.sh [--offline]"; exit 0 ;;
    *) echo "Usage: ./setup.sh [--offline]" >&2; exit 2 ;;
esac

case "$(uname -s)" in
    Darwin)
        studio_java="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
        default_sdk="$HOME/Library/Android/sdk"
        ;;
    *)
        studio_java="/opt/android-studio/jbr"
        default_sdk="$HOME/Android/Sdk"
        ;;
esac

if [ -z "${JAVA_HOME:-}" ] && [ -x "$studio_java/bin/java" ]; then
    export JAVA_HOME="$studio_java"
fi
if [ -n "${JAVA_HOME:-}" ]; then
    java_bin="$JAVA_HOME/bin/java"
else
    java_bin=java
fi
if ! "$java_bin" -version; then
    echo "Set JAVA_HOME to a working JDK. See SETUP.md." >&2
    exit 1
fi

if [ -z "${ANDROID_HOME:-}" ] && [ ! -f local.properties ]; then
    export ANDROID_HOME="${ANDROID_SDK_ROOT:-$default_sdk}"
    if [ ! -d "$ANDROID_HOME" ]; then
        echo "Android SDK missing at $ANDROID_HOME. Set ANDROID_HOME or see SETUP.md." >&2
        exit 1
    fi
fi

./gradlew "$@" :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:compileReleaseKotlin
printf '\nDebug APK: %s/app/build/outputs/apk/debug/app-debug.apk\n' "$PWD"

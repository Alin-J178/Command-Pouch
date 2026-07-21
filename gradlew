#!/bin/sh
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
WRAPPER_URL='https://raw.githubusercontent.com/gradle/gradle/v8.14.4/gradle/wrapper/gradle-wrapper.jar'
WRAPPER_SHA256='7d3a4ac4de1c32b59bc6a4eb8ecb8e612ccd0cf1ae1e99f66902da64df296172'

if [ ! -f "$WRAPPER_JAR" ]; then
    echo 'Downloading the official Gradle 8.14.4 wrapper JAR...'
    mkdir -p "$(dirname "$WRAPPER_JAR")"
    if command -v curl >/dev/null 2>&1; then
        curl -fL --retry 3 "$WRAPPER_URL" -o "$WRAPPER_JAR"
    elif command -v wget >/dev/null 2>&1; then
        wget -O "$WRAPPER_JAR" "$WRAPPER_URL"
    else
        echo 'curl or wget is required for the first Gradle setup.' >&2
        exit 1
    fi

    if command -v sha256sum >/dev/null 2>&1; then
        ACTUAL=$(sha256sum "$WRAPPER_JAR" | awk '{print $1}')
    else
        ACTUAL=$(shasum -a 256 "$WRAPPER_JAR" | awk '{print $1}')
    fi

    if [ "$ACTUAL" != "$WRAPPER_SHA256" ]; then
        rm -f "$WRAPPER_JAR"
        echo "Gradle wrapper checksum mismatch: $ACTUAL" >&2
        exit 1
    fi
fi

if [ -n "${JAVA_HOME:-}" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    JAVA_CMD=java
fi

exec "$JAVA_CMD" -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"

#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID_FILE="$ROOT/android/app/build.gradle.kts"
IOS_FILE="$ROOT/iOS/Rule34Swift.xcodeproj/project.pbxproj"
MACOS_FILE="$ROOT/macOS/Rule34SwiftMac.xcodeproj/project.pbxproj"

read_current() {
    local file="$1"
    local pattern="$2"
    sed -nE "s/.*${pattern}.*/\\1/p" "$file" | head -n 1
}

prompt_version() {
    local platform="$1"
    local current="$2"
    local value

    while true; do
        read -r -p "$platform version [$current]: " value
        value="${value:-$current}"
        if [[ "$value" =~ ^[0-9]+([.][0-9]+)*$ ]]; then
            REPLY="$value"
            return
        fi
        printf 'Invalid version. Use numbers separated by dots, for example 1.2.3.\n' >&2
    done
}

replace_all() {
    local file="$1"
    local old="$2"
    local new="$3"
    OLD_VERSION="$old" NEW_VERSION="$new" perl -0pi -e 's/\Q$ENV{OLD_VERSION}\E/$ENV{NEW_VERSION}/g' "$file"
}

android_current="$(sed -nE 's/^[[:space:]]*versionName = "([^"]+)"/\1/p' "$ANDROID_FILE" | head -n 1)"
ios_current="$(sed -nE 's/.*MARKETING_VERSION = ([^;]+);/\1/p' "$IOS_FILE" | head -n 1)"
macos_current="$(sed -nE 's/.*MARKETING_VERSION = ([^;]+);/\1/p' "$MACOS_FILE" | head -n 1)"

printf 'Current project versions:\n'
printf '  Android: %s\n' "$android_current"
printf '  iOS:     %s\n' "$ios_current"
printf '  macOS:   %s\n\n' "$macos_current"

prompt_version 'Android' "$android_current"
android_new="$REPLY"
prompt_version 'iOS' "$ios_current"
ios_new="$REPLY"
prompt_version 'macOS' "$macos_current"
macos_new="$REPLY"

replace_all "$ANDROID_FILE" "$android_current" "$android_new"
replace_all "$IOS_FILE" "$ios_current" "$ios_new"
replace_all "$MACOS_FILE" "$macos_current" "$macos_new"

printf '\nUpdated project versions:\n'
printf '  Android: %s -> %s\n' "$android_current" "$android_new"
printf '  iOS:     %s -> %s\n' "$ios_current" "$ios_new"
printf '  macOS:   %s -> %s\n' "$macos_current" "$macos_new"

#!/bin/bash
set -euo pipefail

IOS_PROJECT="iOS/Rule34Swift.xcodeproj"
IOS_SCHEME="Rule34Swift"
IOS_PRODUCT_NAME="Alcyone"
MAC_PROJECT="macOS/Rule34SwiftMac.xcodeproj"
MAC_SCHEME="Rule34SwiftMac"
TARGET_APP_NAME="Alcyone-Unsigned.app"
IPA_NAME="Alcyone.ipa"
DMG_NAME="Alcyone.dmg"
ANDROID_APK_NAME="Alcyone.apk"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID_DIR="$ROOT_DIR/android"
ANDROID_LOCAL_PROPERTIES="$ANDROID_DIR/local.properties"
BUILD_ROOT="$(mktemp -d /tmp/r34swift-build.XXXXXX)"
SYMROOT="$BUILD_ROOT/build"
DERIVED_DATA="$BUILD_ROOT/DerivedData"

cleanup() {
  if [ -n "${DMG_MOUNT:-}" ]; then
    hdiutil detach -quiet "$DMG_MOUNT" >/dev/null 2>&1 || true
  fi
  rm -rf "$BUILD_ROOT"
}
trap cleanup EXIT

# Remove AppleDouble files that sometimes appear in shared folders.
find "$ROOT_DIR" -name "._*" -delete || true

# Selection menu or argument check
BUILD_TARGET=""
if [ $# -ge 1 ]; then
  case "$1" in
    iphone|ios)
      BUILD_TARGET="iphone"
      ;;
    mac|macos)
      BUILD_TARGET="mac"
      ;;
    android)
      BUILD_TARGET="android"
      ;;
    github)
      BUILD_TARGET="github"
      ;;
    *)
      echo "Unknown target: $1. Valid targets: ios, mac, android, github"
      exit 1
      ;;
  esac
else
  echo "=== Select Build Target ==="
  echo "1) iPhone (iOS .ipa)"
  echo "2) Mac (native macOS .app)"
  echo "3) Android (.apk)"
  echo "4) GitHub release files (iOS .ipa + macOS .dmg + Android .apk)"
  read -rp "Enter choice [1-4]: " CHOICE
  case "$CHOICE" in
    1)
      BUILD_TARGET="iphone"
      ;;
    2)
      BUILD_TARGET="mac"
      ;;
    3)
      BUILD_TARGET="android"
      ;;
    4)
      BUILD_TARGET="github"
      ;;
    *)
      echo "Invalid choice: $CHOICE"
      exit 1
      ;;
  esac
fi

echo "=== Start project build ($BUILD_TARGET) ==="
echo "Using local temp build root: $BUILD_ROOT"

build_android() {
  echo "=== Building Android APK ==="

  # Pick an SDK installed on the current machine. Keep local.properties local
  # and rewrite stale paths copied from another OS or computer.
  ANDROID_SDK=""
  if [ -f "$ANDROID_LOCAL_PROPERTIES" ]; then
    EXISTING_SDK="$(sed -n 's/^sdk\.dir=//p' "$ANDROID_LOCAL_PROPERTIES" | head -n 1 | sed 's/\\\\:/\:/g; s/\\\\\\\\/\\/g')"
    if [ -n "$EXISTING_SDK" ] && [ -d "$EXISTING_SDK/platform-tools" ] && [ -d "$EXISTING_SDK/platforms" ]; then
      ANDROID_SDK="$EXISTING_SDK"
    fi
  fi

  if [ -z "$ANDROID_SDK" ]; then
    for SDK_CANDIDATE in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
      if [ -n "$SDK_CANDIDATE" ] && [ -d "$SDK_CANDIDATE/platform-tools" ] && [ -d "$SDK_CANDIDATE/platforms" ]; then
        ANDROID_SDK="$SDK_CANDIDATE"
        break
      fi
    done
  fi

  if [ -z "$ANDROID_SDK" ]; then
    echo "Android SDK not found. Install it in Android Studio or set ANDROID_HOME / ANDROID_SDK_ROOT."
    return 1
  fi

  printf 'sdk.dir=%s\n' "$ANDROID_SDK" > "$ANDROID_LOCAL_PROPERTIES"
  echo "Using Android SDK: $ANDROID_SDK"
  cd "$ANDROID_DIR"

  if [ -f "./gradlew" ]; then
    chmod +x ./gradlew
    ./gradlew --no-daemon clean assembleRelease
  else
    echo "Android Gradle wrapper not found: $ANDROID_DIR/gradlew"
    return 1
  fi

  ANDROID_APK_SOURCE="$ANDROID_DIR/app/build/outputs/apk/release/Alcyone.apk"
  if [ ! -f "$ANDROID_APK_SOURCE" ]; then
    echo "Android APK not found: $ANDROID_APK_SOURCE"
    return 1
  fi

  cp "$ANDROID_APK_SOURCE" "$ROOT_DIR/$ANDROID_APK_NAME"
  echo "=== Done: $ROOT_DIR/$ANDROID_APK_NAME ==="
}

if [ "$BUILD_TARGET" = "android" ] || [ "$BUILD_TARGET" = "github" ]; then
  build_android
fi

if [ "$BUILD_TARGET" = "iphone" ] || [ "$BUILD_TARGET" = "github" ]; then
  cd "$ROOT_DIR"
  # Build to local temp directories to avoid VMware Shared Folders I/O issues.
  xcodebuild clean build \
    -project "$IOS_PROJECT" \
    -scheme "$IOS_SCHEME" \
    -configuration Release \
    -sdk iphoneos \
    -destination 'generic/platform=iOS' \
    -derivedDataPath "$DERIVED_DATA" \
    SYMROOT="$SYMROOT" \
    OBJROOT="$BUILD_ROOT/obj" \
    SHARED_PRECOMPS_DIR="$BUILD_ROOT/precomp" \
    CODE_SIGNING_ALLOWED=NO \
    CODE_SIGNING_REQUIRED=NO \
    CODE_SIGN_IDENTITY=""

  echo "=== Build finished. Packaging IPA ==="

  APP_DIR="$SYMROOT/Release-iphoneos"
  cd "$APP_DIR" || { echo "Build output folder not found: $APP_DIR"; exit 1; }

  if [ -d "$IOS_PRODUCT_NAME.app" ]; then
    mv "$IOS_PRODUCT_NAME.app" "$TARGET_APP_NAME"
  else
    echo "Build output not found: $IOS_PRODUCT_NAME.app"
    exit 1
  fi

  echo "=== Preparing IPA package ==="
  IPA_STAGING="$BUILD_ROOT/ipa-staging"
  IPA_PAYLOAD="$IPA_STAGING/Payload"
  mkdir -p "$IPA_PAYLOAD"
  ditto "$TARGET_APP_NAME" "$IPA_PAYLOAD/$IOS_PRODUCT_NAME.app"

  # LiveContainer expects an IPA archive containing Payload/<AppName>.app.
  # Keep the app bundle's executable bits, symlinks, and resource metadata.
  (
    cd "$IPA_STAGING"
    /usr/bin/zip -qry "$BUILD_ROOT/$IPA_NAME" Payload
  )

  if ! /usr/bin/unzip -tq "$BUILD_ROOT/$IPA_NAME" >/dev/null; then
    echo "IPA archive is invalid: $BUILD_ROOT/$IPA_NAME"
    exit 1
  fi
  IPA_FILE_LIST="$BUILD_ROOT/ipa-file-list.txt"
  /usr/bin/unzip -Z1 "$BUILD_ROOT/$IPA_NAME" > "$IPA_FILE_LIST"
  if ! grep -Fq "Payload/$IOS_PRODUCT_NAME.app/" "$IPA_FILE_LIST"; then
    echo "IPA is missing Payload/$IOS_PRODUCT_NAME.app"
    exit 1
  fi

  ditto "$BUILD_ROOT/$IPA_NAME" "$ROOT_DIR/$IPA_NAME"

  echo "=== Done: $ROOT_DIR/$IPA_NAME ==="
fi

if [ "$BUILD_TARGET" = "mac" ] || [ "$BUILD_TARGET" = "github" ]; then
  # The iOS packaging step changes the working directory; resolve project paths from the repo root.
  cd "$ROOT_DIR"
  # Build the independent native macOS application.
  xcodebuild clean build \
    -project "$MAC_PROJECT" \
    -scheme "$MAC_SCHEME" \
    -configuration Release \
    -destination 'platform=macOS' \
    -derivedDataPath "$DERIVED_DATA" \
    SYMROOT="$SYMROOT" \
    OBJROOT="$BUILD_ROOT/obj" \
    SHARED_PRECOMPS_DIR="$BUILD_ROOT/precomp" \
    CODE_SIGNING_ALLOWED=NO \
    CODE_SIGNING_REQUIRED=NO \
    CODE_SIGN_IDENTITY=""

  echo "=== Build finished. Packaging macOS App ==="

  APP_DIR="$SYMROOT/Release"
  cd "$APP_DIR" || { echo "Build output folder not found: $APP_DIR"; exit 1; }

  TARGET_MAC_APP="Alcyone.app"

  echo "=== Applying ad-hoc signature ==="
  codesign --force --deep --sign - "$TARGET_MAC_APP"

  # Keep native macOS build products alongside the macOS project.
  echo "=== Copying app to macOS/build ==="
  mkdir -p "$ROOT_DIR/macOS/build"
  rm -rf "$ROOT_DIR/macOS/build/$TARGET_MAC_APP"
  cp -R "$TARGET_MAC_APP" "$ROOT_DIR/macOS/build/"

  echo "=== Done: $ROOT_DIR/macOS/build/$TARGET_MAC_APP ==="

  if [ "$BUILD_TARGET" = "github" ]; then
    echo "=== Creating macOS DMG ==="
    DMG_ROOT="$BUILD_ROOT/dmg-root"
    DMG_MOUNT="$BUILD_ROOT/dmg-mount"
    TEMP_DMG="$BUILD_ROOT/Alcyone-rw.dmg"
    mkdir -p "$DMG_ROOT"
    ditto "$ROOT_DIR/macOS/build/$TARGET_MAC_APP" "$DMG_ROOT/$TARGET_MAC_APP"
    mkdir -p "$DMG_MOUNT"
    rm -f "$ROOT_DIR/$DMG_NAME"

    hdiutil create \
      -volname "Alcyone" \
      -srcfolder "$DMG_ROOT" \
      -ov \
      -format UDRW \
      "$TEMP_DMG"

    hdiutil attach \
      -readwrite \
      -noverify \
      -noautoopen \
      -mountpoint "$DMG_MOUNT" \
      "$TEMP_DMG"

    osascript - "$DMG_MOUNT" <<'APPLESCRIPT'
on run argv
  set mountFolder to POSIX file (item 1 of argv) as alias
  set applicationsFolder to POSIX file "/Applications" as alias

  tell application "Finder"
    make new alias file at mountFolder to applicationsFolder with properties {name:"Applications"}
  end tell
end run
APPLESCRIPT

    swift "$ROOT_DIR/macOS/Scripts/SetDMGApplicationsIcon.swift" "$DMG_MOUNT/Applications"

    osascript - "$DMG_MOUNT" <<'APPLESCRIPT'
on run argv
  set mountFolder to POSIX file (item 1 of argv) as alias
  tell application "Finder"
    open mountFolder
    set current view of front Finder window to icon view
    set toolbar visible of front Finder window to false
    set statusbar visible of front Finder window to false
    set bounds of front Finder window to {120, 100, 1020, 660}

    tell icon view options of front Finder window
      set arrangement to not arranged
      set icon size to 112
      set text size to 14
      set label position to bottom
      set background color to {43690, 58853, 42148}
    end tell

    set position of item "Alcyone.app" of mountFolder to {225, 225}
    set position of item "Applications" of mountFolder to {690, 225}
    close front Finder window
  end tell
end run
APPLESCRIPT

    sync
    hdiutil detach -quiet "$DMG_MOUNT"
    DMG_MOUNT=""

    hdiutil convert "$TEMP_DMG" \
      -ov \
      -format UDZO \
      -o "$ROOT_DIR/$DMG_NAME"

    echo "=== GitHub release files ready ==="
    echo "iOS: $ROOT_DIR/$IPA_NAME"
    echo "macOS: $ROOT_DIR/$DMG_NAME"
    echo "Android: $ROOT_DIR/$ANDROID_APK_NAME"
  fi
fi

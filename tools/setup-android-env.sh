#!/usr/bin/env bash
# Bootstraps the Android build toolchain inside the sandbox.
# Safe to re-run: it skips steps that are already done.
set -euo pipefail

SDK_DIR=/opt/android-sdk
CMDLINE_URL=https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
COMPILE_SDK=35
BUILD_TOOLS=35.0.0

mkdir -p /opt /tmp/setup

# --- JDK 17 ---------------------------------------------------------------
# Prefer an already-installed JDK 17 (mise), otherwise download Adoptium.
JDK_DIR=/opt/jdk
if ls /root/.local/share/mise/installs/java/17*/bin/javac >/dev/null 2>&1; then
  JAVA_HOME=$(ls -d /root/.local/share/mise/installs/java/17* | head -1)
elif ls "$JDK_DIR"/jdk-17*/bin/javac >/dev/null 2>&1; then
  JAVA_HOME=$(ls -d "$JDK_DIR"/jdk-17* | head -1)
else
  echo "Installing JDK 17..."
  mkdir -p "$JDK_DIR"
  curl -sSL -o /tmp/setup/jdk17.tar.gz "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
  tar xzf /tmp/setup/jdk17.tar.gz -C "$JDK_DIR"
  JAVA_HOME=$(ls -d "$JDK_DIR"/jdk-17* | head -1)
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
echo "JAVA_HOME=$JAVA_HOME"

# --- Android SDK ----------------------------------------------------------
if [ ! -x "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "Installing cmdline-tools..."
  mkdir -p "$SDK_DIR/cmdline-tools"
  curl -sSL -o /tmp/setup/cmdline.zip "$CMDLINE_URL"
  (cd "$SDK_DIR/cmdline-tools" && unzip -oq /tmp/setup/cmdline.zip && rm -rf latest && mv cmdline-tools latest)
fi

echo "Accepting licenses..."
yes | "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" --licenses >/dev/null 2>&1 || true

echo "Installing SDK packages..."
"$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" \
  "platform-tools" "platforms;android-$COMPILE_SDK" "build-tools;$BUILD_TOOLS" "build-tools;34.0.0" >/dev/null

echo "SETUP OK"

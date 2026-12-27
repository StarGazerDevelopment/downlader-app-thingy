#!/usr/bin/env bash
# One-shot Android build environment for a fresh sandbox/CI machine.
#
# Installs JDK 17 + Android SDK (cmdline-tools, platform-tools, platform-35,
# build-tools-35), writes local.properties, configures the Gradle proxy and
# generates the Gradle wrapper. Idempotent: safe to re-run.
#
#   bash scripts/setup-android.sh
#
set -euo pipefail

JDK_DIR="${JDK_DIR:-/opt/jdk}"
SDK_DIR="${SDK_DIR:-/opt/android-sdk}"
CMDLINE_ZIP_URL="https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
GRADLE_WRAPPER_VERSION="${GRADLE_WRAPPER_VERSION:-8.11.1}"
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

log() { printf '\n\033[1m==> %s\033[0m\n' "$*"; }

# --- proxy (taken from the environment when present) -------------------------
PROXY_HOST=""
PROXY_PORT=""
PROXY_URL="${HTTPS_PROXY:-${https_proxy:-${HTTP_PROXY:-}}}"
if [ -n "$PROXY_URL" ]; then
  stripped="${PROXY_URL#*://}"
  stripped="${stripped%%/*}"
  PROXY_HOST="${stripped%%:*}"
  PROXY_PORT="${stripped##*:}"
  [ "$PROXY_HOST" = "$PROXY_PORT" ] && PROXY_PORT=""
fi
CURL_PROXY_ARGS=()
[ -n "$PROXY_URL" ] && CURL_PROXY_ARGS=(--proxy "$PROXY_URL")

# --- JDK 17 -----------------------------------------------------------------
if ! ls "$JDK_DIR"/jdk-17* >/dev/null 2>&1; then
  log "Installing Temurin JDK 17 into $JDK_DIR"
  mkdir -p "$JDK_DIR"
  curl -fsSL "${CURL_PROXY_ARGS[@]}" -o /tmp/jdk17.tar.gz \
    "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
  tar xzf /tmp/jdk17.tar.gz -C "$JDK_DIR"
  rm -f /tmp/jdk17.tar.gz
else
  log "JDK 17 already present"
fi
JDK_HOME="$(ls -d "$JDK_DIR"/jdk-17* | head -1)"
export JAVA_HOME="$JDK_HOME"
export PATH="$JAVA_HOME/bin:$PATH"

# --- Android SDK ------------------------------------------------------------
if [ ! -x "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" ]; then
  log "Installing Android cmdline-tools into $SDK_DIR"
  mkdir -p "$SDK_DIR/cmdline-tools"
  curl -fsSL "${CURL_PROXY_ARGS[@]}" -o /tmp/cmdline-tools.zip "$CMDLINE_ZIP_URL"
  rm -rf "$SDK_DIR/cmdline-tools/latest" "$SDK_DIR/cmdline-tools/cmdline-tools"
  unzip -q /tmp/cmdline-tools.zip -d "$SDK_DIR/cmdline-tools"
  mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
  rm -f /tmp/cmdline-tools.zip
else
  log "Android cmdline-tools already present"
fi

log "Accepting SDK licenses"
yes | "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" --licenses >/dev/null 2>&1 || true

log "Installing SDK packages (platform-tools, platform-35, build-tools-35)"
"$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" \
  "platform-tools" "platforms;android-35" "build-tools;35.0.0" 2>&1 | tail -3

# --- local.properties -------------------------------------------------------
log "Writing local.properties"
echo "sdk.dir=$SDK_DIR" > "$REPO_ROOT/local.properties"

# --- user-level Gradle config (proxy + java home, never committed) ----------
GRADLE_USER_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}"
mkdir -p "$GRADLE_USER_HOME_DIR"
{
  echo "org.gradle.java.home=$JDK_HOME"
  if [ -n "$PROXY_HOST" ]; then
    echo "systemProp.http.proxyHost=$PROXY_HOST"
    [ -n "$PROXY_PORT" ] && echo "systemProp.http.proxyPort=$PROXY_PORT"
    echo "systemProp.https.proxyHost=$PROXY_HOST"
    [ -n "$PROXY_PORT" ] && echo "systemProp.https.proxyPort=$PROXY_PORT"
    echo "systemProp.http.nonProxyHosts=localhost|127.0.0.1|[::1]"
  fi
} > "$GRADLE_USER_HOME_DIR/gradle.properties"
log "Wrote $GRADLE_USER_HOME_DIR/gradle.properties"

# --- Gradle wrapper ---------------------------------------------------------
if [ ! -f "$REPO_ROOT/gradlew" ]; then
  log "Generating Gradle wrapper ($GRADLE_WRAPPER_VERSION)"
  (cd "$REPO_ROOT" && gradle wrapper --gradle-version "$GRADLE_WRAPPER_VERSION" --distribution-type bin)
fi

log "Environment ready"
echo "  JAVA_HOME=$JDK_HOME"
echo "  ANDROID_SDK=$SDK_DIR"
echo "  Build: export JAVA_HOME=$JDK_HOME && ./gradlew :app:assembleRelease"

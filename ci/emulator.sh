#!/bin/bash
# Android TV emulator for CI. Installing and booting one takes about 90s, so CI saves a booted
# one in its cache and resumes that in a few seconds.
#   bash ci/emulator.sh save <api>    install it, boot it once and save it for the cache
#   bash ci/emulator.sh start <api>   bring it up as emulator-5554, from the saved copy if there is one
set -euo pipefail
API=$2
IMAGE="system-images;android-$API;android-tv;x86"
TV=emulator-5554
LOG=${RUNNER_TEMP:-/tmp}/emulator.log
export ANDROID_AVD_HOME=$HOME/.android/avd
export PATH=$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH
AVD=$ANDROID_AVD_HOME/test.avd
# Later CI steps need adb too.
[ -z "${GITHUB_PATH:-}" ] || echo "$ANDROID_HOME/platform-tools" >> "$GITHUB_PATH"

install() {
  (yes 2>/dev/null || true) | sdkmanager --install emulator platform-tools "$IMAGE" >/dev/null
  mkdir -p "$ANDROID_AVD_HOME"
  echo no | avdmanager create avd --force -n test --package "$IMAGE" --device tv_1080p >/dev/null
  echo "hw.cpu.ncore=4" >> "$AVD/config.ini"
}

# Creates ~/.android/adbkey if there is none. The emulator only trusts the key it was booted with,
# so the key must exist before the first boot and be cached with the emulator. It opens nothing else.
adb_key() { adb start-server >/dev/null 2>&1; [ -s "$HOME/.android/adbkey" ]; }

# Usage: boot <seconds to wait> <emulator options>
boot() {
  local limit=$((SECONDS + $1)); shift
  "$ANDROID_HOME/emulator/emulator" -port 5554 -avd test -no-window -gpu swiftshader_indirect \
    -noaudio -no-boot-anim -no-metrics "$@" > "$LOG" 2>&1 &
  local pid=$!
  until [ "$(timeout 5 adb -s $TV shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do
    kill -0 $pid 2>/dev/null && [ $SECONDS -lt $limit ] || { tail -40 "$LOG" >&2; return 1; }
    sleep 0.5
  done
}

cold_boot() {
  boot 300 -no-snapshot
  for s in window_animation_scale transition_animation_scale animator_duration_scale; do
    adb -s $TV shell settings put global $s 0
  done
  # Play Store has to approve each install, and it updates itself while the tests run. Android then
  # waits 17s for an answer that never comes, so installs over adb skip that step.
  adb -s $TV shell settings put global verifier_verify_adb_installs 0
}

# Makes the saved copy smaller, so every run downloads less. Android leaves old data in memory it no
# longer uses, and the snapshot would keep it. dd fills its buffers with zeros, which pack to nothing.
clear_free_memory() {
  adb -s $TV shell '
    mb=$(( ($(sed -n "s/^MemAvailable: *\([0-9]*\).*/\1/p" /proc/meminfo) / 1024 - 250) / 3 ))
    for i in 1 2 3; do dd if=/dev/zero of=/dev/null bs=${mb}m count=4 2>/dev/null & done; wait
    echo "Cleared about $((mb * 3)) MB of unused memory"'
  sleep 5 # let Android settle again
}

# Drops the parts of the emulator for other CPUs and for showing a window.
trim_emulator() {
  local e=$ANDROID_HOME/emulator
  rm -rf "$e"/qemu/linux-x86_64/qemu-system-{armel,aarch64}{,-headless} "$e"/qemu/linux-x86_64/qemu-system-{x86_64,i386} \
    "$e"/lib64/qt/lib/libQt6WebEngine* "$e"/lib64/qt/{resources,libexec}/qtwebengine_* "$e"/lib64/vulkan/layers/libVkLayer_khronos_validation.so
}

stop() {
  adb -s $TV emu kill >/dev/null 2>&1 || true
  for _ in $(seq 40); do pgrep -f qemu-system >/dev/null || return 0; sleep 0.5; done
  pkill -9 -f qemu-system || true
}

adb_key
case $1 in
  save)
    install
    cold_boot
    sleep 20 # let the first boot's background work finish, so tests start on a quiet TV
    clear_free_memory
    adb -s $TV emu avd snapshot save ready
    [ -s "$AVD/snapshots/ready/ram.bin" ] || { echo "The snapshot wasn't saved." >&2; exit 1; }
    stop
    trim_emulator ;;
  start)
    if [ -d "$AVD/snapshots/ready" ]; then
      boot 60 -snapshot ready -no-snapshot-save && { echo "Resumed the saved emulator in ${SECONDS}s"; exit 0; }
      echo "::warning::The saved emulator didn't resume, booting it from cold."
      stop
    else
      install
    fi
    cold_boot
    echo "Booted from cold in ${SECONDS}s" ;;
  *) echo "Usage: bash ci/emulator.sh save|start <api>" >&2; exit 1 ;;
esac

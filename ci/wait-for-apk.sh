#!/bin/sh
# Waits for this CI run's build job to finish, then puts its APK in out/tvhome.apk.
# Lets the emulator start while the build is still going. Needs GH_TOKEN with actions: read.
set -e
run="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"
for _ in $(seq 150); do
  # Only this attempt's build counts. A re-run still lists the APK of the attempt before it, and
  # testing that one would let the release job publish a new APK nobody tested.
  result=$(gh api "$run/attempts/$GITHUB_RUN_ATTEMPT/jobs" --jq '.jobs[] | select(.name == "build") | .conclusion // ""') || result=
  case "$result" in
    "") sleep 2 ;;
    success)
      # The newest one, which is also what the release job downloads.
      id=$(gh api "$run/artifacts?name=tvhome-apk" --jq '.artifacts | max_by(.id) | .id // ""')
      [ -n "$id" ] || { echo "The build passed but left no APK." >&2; exit 1; }
      zip=$(mktemp)
      gh api "repos/$GITHUB_REPOSITORY/actions/artifacts/$id/zip" > "$zip"
      unzip -oq "$zip" -d out
      rm -f "$zip"
      echo "Testing artifact $id: $(sha256sum out/tvhome.apk)"
      exit 0 ;;
    *) echo "The build job ended with: $result" >&2; exit 1 ;;
  esac
done
echo "The build didn't finish within 5 minutes." >&2; exit 1

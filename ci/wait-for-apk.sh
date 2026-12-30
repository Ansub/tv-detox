#!/bin/sh
# Waits for this CI run's build job to upload the APK, then puts it in out/tvhome.apk.
# Lets the emulator start while the build is still going. Needs GH_TOKEN with actions: read.
set -e
api="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"
for _ in $(seq 150); do
  # Read the build's result before trying the download, so a build that finishes in between isn't missed.
  result=$(gh api "$api/jobs?filter=latest" --jq '.jobs[] | select(.name == "build") | .conclusion // ""') || result=
  if [ -z "$result" ] || [ "$result" = success ]; then
    gh run download "$GITHUB_RUN_ID" --repo "$GITHUB_REPOSITORY" -n tvhome-apk -D out 2>/dev/null && exit 0
  else
    echo "The build job ended with: $result" >&2; exit 1
  fi
  sleep 2
done
echo "No APK after 5 minutes." >&2; exit 1

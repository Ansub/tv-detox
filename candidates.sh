#!/bin/sh
# Lists every app on your TV with the facts you need to clean it up safely. Changes nothing.
#
#   sh candidates.sh <TV_IP>
#
# One line per app, grouped by verdict:
#
#   VERDICT  STATE  PACKAGE                            WHAT IT IS
#
#   never    the TV needs it, or Android keeps it running whatever you do. Leave it on.
#   keep     it carries a feature (casting, search, Live TV). Turn it off only if you don't use it.
#   safe     commonly preinstalled junk: ads, sponsored rows, unused vendor and Google apps.
#   review   nothing known about it. If you're not sure, leave it on.
#
# State is on or off, so what's already turned off never gets undone by accident.
#
# "never" also covers apps Android marks PERSISTENT: pm disable-user does not stick on those,
# so they come back on their own. Read-only, safe to run any time, same on any Android TV or
# Google TV. docs/debloat.md says what to do with the list.
set -e
cd "$(dirname "$0")" 2>/dev/null || true

TARGET="$1"
[ -n "$TARGET" ] || { echo "Usage: sh candidates.sh <TV_IP>" >&2; exit 1; }
command -v adb >/dev/null 2>&1 || {
  echo "adb is missing. Install platform-tools first:" >&2
  echo "  Mac:     brew install android-platform-tools" >&2
  echo "  Windows: https://developer.android.com/tools/releases/platform-tools" >&2
  exit 1; }

# An IP gets :5555 added; an adb serial (like emulator-5554) is used as is.
case "$TARGET" in
  *.*.*.*:*) TV=$TARGET ;;
  *.*.*.*)   TV=$TARGET:5555 ;;
  *)         TV=$TARGET ;;
esac
case "$TV" in *:*) adb connect "$TV" >/dev/null 2>&1 || true ;; esac
[ "$(adb -s "$TV" get-state 2>/dev/null)" = device ] || {
  echo "Can't reach $TV. Is the TV on, on this network, with debugging allowed?" >&2; exit 1; }

sh_tv() { _rc=0; _out=$(adb -s "$TV" shell "$@" </dev/null 2>/dev/null) || _rc=$?; printf '%s\n' "$_out" | tr -d '\r'; return $_rc; }
# If the TV drops off halfway, stop: a half-read list would give wrong verdicts.
lost() { echo "Lost the connection to $TV while reading the app list. Nothing was changed. Run it again." >&2; exit 1; }

[ -s packages.txt ] || { echo "Missing packages.txt. Download the whole repository." >&2; exit 1; }

dump=$(sh_tv dumpsys package) || lost
all=$(sh_tv pm list packages) || lost
off=$(sh_tv pm list packages -d) || lost
# Android erases the Wi-Fi networks an app saved when that app is turned off. Empty on Ethernet.
# Without the "Wi-Fi is" line the saved list wasn't read, and a timed-out dump may have stopped before it.
wifi_unread=
wifi=$(sh_tv "dumpsys wifi | grep -o -E 'cname=[^ ]*|^Wi-Fi is [a-z]+|DUMP TIMEOUT'") || wifi_unread=1
printf '%s\n' "$wifi" | grep -q '^Wi-Fi is ' || wifi_unread=1
! printf '%s\n' "$wifi" | grep -q 'DUMP TIMEOUT' || wifi_unread=1
wifi=$(printf '%s\n' "$wifi" | sed -n 's/^cname=//p' | sort -u)
printf '%s\n' "$dump" | grep -q 'Package \[' || lost
printf '%s\n' "$all" | grep -q '^package:' || lost
all=$(printf '%s\n' "$all" | sed -n 's/^package://p')
off=$(printf '%s\n' "$off" | sed -n 's/^package://p')

tmp=$(mktemp -d 2>/dev/null || mktemp -d -t tvcand)
trap 'rm -rf "$tmp"' EXIT

# One call reads every package's flags, so this stays quick on a slow TV.
printf '%s\n' "$dump" | awk '
  /^[[:space:]]*Package \[/ { n=$0; sub(/.*\[/,"",n); sub(/\].*/,"",n); cur=n; seen=0; next }
  cur!="" && !seen && /pkgFlags=\[/ { l=$0; sub(/.*pkgFlags=\[/,"",l); sub(/\].*/,"",l); print cur "\t" l; seen=1 }
' | sort -u > "$tmp/flags"

printf '%s\n' "$all" > "$tmp/all"
printf '%s\n' "$off" > "$tmp/off"
printf '%s\n' "$wifi" > "$tmp/wifi"

awk -F'\t' -v tmp="$tmp" '
  BEGIN {
    while ((getline l < "packages.txt") > 0) {
      sub(/\r$/, "", l)
      if (l ~ /^#/ || l == "") continue
      split(l,y,"\t")
      if (y[1] !~ /^(never|keep|safe|review)$/ || y[2] == "" || y[2] in verdict) exit 1
      verdict[y[2]]=y[1]; NM[y[2]]=y[4]
    }
    while ((getline l < (tmp "/flags")) > 0) { split(l,y,"\t"); FL[y[1]]=y[2] }
    while ((getline l < (tmp "/off")) > 0) OF[l]=1
    while ((getline l < (tmp "/wifi")) > 0) if (l!="") WF[l]=1
    ORD["never"]=0; ORD["keep"]=1; ORD["safe"]=2; ORD["review"]=3
    while ((getline l < (tmp "/all")) > 0) {
      p=l; st=(p in OF) ? "off" : "on"
      if (FL[p] ~ /PERSISTENT/) v="never"
      else if (p in WF) v="never"
      else v=(p in verdict) ? verdict[p] : "review"
      name=(p in NM) ? NM[p] : ""
      if (FL[p] ~ /PERSISTENT/) name=(name=="" ? "" : name " ") "(Android keeps it running)"
      if (p in WF) name=(name=="" ? "" : name " ") "(saved your Wi-Fi: turning it off erases the network)"
      printf "%d\t%s\t%s\t%s\t%s\n", ORD[v], v, st, p, name
      C[v]++
    }
    printf "SUMMARY\t%s\t%s\t%s\n", C["never"]+0, C["keep"]+0, C["safe"]+0 > (tmp "/summary")
    printf "%d\n", C["review"]+0 >> (tmp "/summary")
    close(tmp "/summary")
    exit
  }
' | sort -k1,1n -k4,4 | cut -f2-

[ -s "$tmp/summary" ] || { echo "Couldn't sort the app list. Nothing was changed." >&2; exit 1; }
n() { awk -v k="$1" 'NR==1{print $k}' "$tmp/summary" 2>/dev/null; }
echo
echo "never $(n 2) | keep $(n 3) | safe $(n 4) | review $(awk 'NR==2{print $1}' "$tmp/summary" 2>/dev/null)"
echo
echo "safe = commonly preinstalled junk. review = unknown, so leave it on unless you know it."
if [ -n "$wifi_unread" ]; then
  echo "Couldn't read the whole Wi-Fi list, so the app that saved your Wi-Fi may not be marked. Turning it off"
  echo "erases the network: check with rule 5 in docs/debloat.md first. If this TV has no Wi-Fi, ignore this."
fi
echo "Before turning anything off, read docs/debloat.md and ask someone before every change."

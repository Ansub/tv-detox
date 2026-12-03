#!/bin/sh
# Installs the home screen on your TV and makes it the default. Only needs adb.
#
#   sh install.sh <TV_IP>                          your TV apps, picked for you
#   sh install.sh <TV_IP> "com.netflix.ninja,com.google.android.youtube.tv"
#   sh install.sh <TV_IP> "" "bluetooth,sound,picture"   adds settings shortcuts by the clock
#   CLOCK=24 sh install.sh <TV_IP>               24-hour clock (12, 24, or auto for the TV's own)
#   OPENAI_KEY=sk-... sh install.sh <TV_IP>      adds the Ask screen's key (kept on the TV only)
#   WAKE=on sh install.sh <TV_IP>                let the TV answer to the word "tv" (off by default:
#                                                the microphone light blinks while it listens)
#   FAKE_INPUT=1 sh install.sh <emulator>        testing only: add a throwaway TV input, so an
#                                                emulator with no HDMI ports still has one to draw
#
# On Google TV (Chromecast with Google TV and others) the TV's own home screen is left on.
# GOOGLE_TV=1 turns it off anyway; only do that if you can reconnect over USB or port 5555.
#
# Uses out/tvhome.apk if you built it, otherwise downloads the latest release.
set -e
cd "$(dirname "$0")"

TARGET="$1"; APPS="$2"; QUICK="$3"; KEY=${OPENAI_KEY:-}; AI_BASE=${AI_BASE:-}; AI_MODEL=${AI_MODEL:-}
[ -n "$TARGET" ] || { echo "Usage: OPENAI_KEY=sk-... [AI_BASE=https://...] [AI_MODEL=...] sh install.sh <TV_IP> [\"app1,app2,...\"] [\"bluetooth,sound,picture\"]" >&2; exit 1; }
# All of these go through the TV's shell inside double quotes, so a quote mark, $, ` or \ would break
# out. A line break cannot break out, but it would ride inside the value and break the request later.
case "$APPS$QUICK$KEY$AI_BASE$AI_MODEL" in *[\"\$\`\\]*|*'
'*) echo "The app list, key or AI address has a quote mark, dollar sign, backtick, backslash or line break, which the TV can't take. Remove it and run again." >&2; exit 1 ;; esac
case "$AI_BASE" in ''|https://*) ;; *) echo "AI_BASE must start with https://." >&2; exit 1 ;; esac
# The app only sends a key to these two hosts, so anything else would be dropped on the TV and this
# script would still say it worked. The host is compared exactly, path and port included.
_ai_host=${AI_BASE#https://}
_ai_host=${_ai_host%%/*}
case "$_ai_host" in
  ''|api.openai.com|api.openai.com:443|opencode.ai|opencode.ai:443) ;;
  *) echo "AI_BASE must be https://api.openai.com or https://opencode.ai (what the app is allowed to use)." >&2; exit 1 ;;
esac
# The app's default model is OpenAI's. Sending it to another provider fails every question, and the
# screen can only say it could not get an answer.
case "$_ai_host" in
  opencode.ai*) [ -n "$AI_MODEL" ] || { echo "opencode.ai needs AI_MODEL too, for example AI_MODEL=deepseek-v4.1-flash." >&2; exit 1; } ;;
esac
# The app refuses a longer key, and a refused key would be another silent "done".
[ ${#KEY} -le 200 ] || { echo "That key is longer than 200 characters, so the TV would refuse it. Check the key and run again." >&2; exit 1; }
# The TV drops an address or model name over these lengths, and without the address it also drops
# the key. Saying so here beats an install that reports success and an Ask screen with no key.
[ ${#AI_BASE} -le 120 ] || { echo "That AI address is longer than 120 characters, so the TV would drop it." >&2; exit 1; }
[ ${#AI_MODEL} -le 60 ] || { echo "That model name is longer than 60 characters, so the TV would drop it." >&2; exit 1; }
command -v adb >/dev/null 2>&1 || {
  echo "adb is missing. Install it first:" >&2
  echo "  Mac:     brew install android-platform-tools" >&2
  echo "  Windows: https://developer.android.com/tools/releases/platform-tools" >&2
  exit 1; }

# An IP gets :5555 added; an adb serial (like emulator-5554) is used as is.
case "$TARGET" in
  *.*.*.*:*) TV=$TARGET ;;
  *.*.*.*)   TV=$TARGET:5555 ;;
  *)         TV=$TARGET ;;
esac
case "$TV" in *:*) adb connect "$TV" >/dev/null || true ;; esac

state=$(adb -s "$TV" get-state 2>&1 || true)
case "$state" in
  device) ;;
  *unauthorized*) echo "Your TV is asking \"Allow debugging?\". Press Allow (tick \"Always allow\"), then run this again." >&2; exit 1 ;;
  *) echo "Can't reach $TV. Check the TV is on, on the same Wi-Fi, and has USB/network debugging turned on." >&2; exit 1 ;;
esac

APK=out/tvhome.apk
if [ ! -f "$APK" ]; then
  APK=$(mktemp -d)/tvhome.apk
  echo "Downloading the home screen…"
  curl -fsSL -o "$APK" https://github.com/Ansub/tv-detox/releases/latest/download/tvhome.apk
fi

echo "Installing… If your TV shows a Google Play Protect message, follow it on the TV to allow the install."
if ! out=$(adb -s "$TV" install -r "$APK" 2>&1); then
  case "$out" in
    *UPDATE_INCOMPATIBLE*) echo "Replacing an older copy signed with a different key…"
                           adb -s "$TV" uninstall com.ansub.tvhome >/dev/null; adb -s "$TV" install "$APK" ;;
    *) echo "$out" >&2; exit 1 ;;
  esac
fi

# Testing only: a TV input service with nothing behind it, for an emulator, which has no HDMI
# ports. undo.sh removes it again. On a real TV there is no reason to turn this on.
if [ "$FAKE_INPUT" = 1 ]; then
  FAKE=ci/fake-input/out/fakeinput.apk
  [ -f "$FAKE" ] || sh ci/fake-input/build.sh
  echo "Installing the test input (emulators only)…"
  adb -s "$TV" install -r "$FAKE" >/dev/null
fi

if [ -n "$APPS" ] || [ -n "$QUICK" ] || [ -n "$CLOCK" ] || [ -n "$FAKE_INPUT" ]; then
  # The stamp makes the app apply this list once, even if Android later replays this start.
  set -- --es stamp "$(date +%s)"
  [ -n "$APPS" ] && set -- "$@" --es apps "\"$APPS\""
  [ -n "$QUICK" ] && set -- "$@" --es quick "\"$QUICK\""
  [ -n "$CLOCK" ] && set -- "$@" --es clock "\"$CLOCK\""
  [ "$FAKE_INPUT" = 1 ] && set -- "$@" --es fakeinputs 1
  adb -s "$TV" shell am start -n com.ansub.tvhome/.MainActivity "$@" >/dev/null
fi

# Ask's settings are sent on every install, so a plain run means "wake off"; a TV left listening
# would keep listening. The key stays on the TV and is only used by the Ask screen.
if [ "${WAKE:-off}" = "on" ]; then set -- --es wake on; else set -- --es wake off; fi
if [ -n "$KEY" ]; then
  # The address is always sent, even the default one: leaving it out would keep whatever was
  # stored on the TV, including an address something else managed to write there.
  set -- "$@" --es key "\"$KEY\"" --es base "\"${AI_BASE:-https://api.openai.com/v1}\""
  if [ -n "$AI_MODEL" ]; then set -- "$@" --es model "\"$AI_MODEL\""; fi
fi
_said=$(adb -s "$TV" shell am start -n com.ansub.tvhome/.Configure "$@" 2>&1) \
  || { echo "The Ask settings did not reach the TV. Check the connection and run this again." >&2; exit 1; }
# The adb output can echo the command it failed on, key included, so it is never printed.
case "$_said" in
  *Denial*|*Permission*) echo "The TV refused the settings screen. Update the app on the TV, then run this again." >&2; exit 1 ;;
  *Error*|*error*|*Exception*) echo "Could not save the Ask settings on the TV. Check the connection and run this again." >&2; exit 1 ;;
esac

ME=com.ansub.tvhome/.MainActivity
# Ask and the wake word both record, and the TV's speech recognition will not listen without the
# permission. Granting it here means no permission box on the TV.
adb -s "$TV" shell pm grant com.ansub.tvhome android.permission.RECORD_AUDIO >/dev/null 2>&1 \
  || echo "The TV would not take the microphone permission from here. Ask will ask for it on the TV instead." >&2
# Keeps adb's exit status, so a failed command on the TV counts as failed here.
sh_tv() { _rc=0; _out=$(adb -s "$TV" shell "$@") || _rc=$?; [ -z "$_out" ] || printf '%s\n' "$_out" | tr -d '\r'; return $_rc; }
current_home() { sh_tv cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1; }

# Read a foreground component; an empty result cannot verify Home routing.
foreground() {
  front=$(sh_tv dumpsys window 2>/dev/null | grep -m1 mCurrentFocus)
  case "$front" in
    */*) ;;
    *) front=$(sh_tv dumpsys activity activities 2>/dev/null | grep -m1 -E 'mResumedActivity|topResumedActivity') ;;
  esac
  printf '%s\n' "$front" | grep -oE '[[:alnum:]_.]+/[[:alnum:]_.$]+' | head -1
}
# Philips routes Home through this app. Verify a transition from another screen.
home_opens_me() {
  case "$1" in
    "$ME") return 0 ;;
    org.droidtv.homeintentresolver/*) ;;
    *) return 1 ;;
  esac
  sh_tv am start -W -a android.settings.SETTINGS >/dev/null 2>&1 || return 1
  away=
  for _try in 1 2 3 4 5; do
    sleep 1
    front=$(foreground)
    case "$front" in
      com.ansub.tvhome/*|"") ;;
      */*) away=1; break ;;
    esac
  done
  [ -n "$away" ] || return 1
  sh_tv input keyevent KEYCODE_HOME >/dev/null 2>&1 || return 1
  for _try in 1 2 3 4 5; do
    sleep 1
    front=$(foreground)
    case "$front" in
      "$ME"|com.ansub.tvhome/com.ansub.tvhome.MainActivity) return 0 ;;
    esac
  done
  return 1
}

# Make it the default home: the role (Android 10+) and the classic way.
if [ "$(sh_tv getprop ro.build.version.sdk)" -ge 29 ]; then
  sh_tv cmd role add-role-holder --user 0 android.app.role.HOME com.ansub.tvhome >/dev/null 2>&1 || true
fi
sh_tv cmd package set-home-activity "$ME" >/dev/null 2>&1 || true

# Known TV home screens that are safe to turn off.
LAUNCHERS="com.google.android.tvlauncher com.google.android.apps.tv.launcherx com.google.android.leanbacklauncher
  com.mitv.tvhome com.amazon.tv.launcher"

# Only known launchers get turned off. Settings, setup and System UI also answer Home, and
# the TV needs them to start, so they, unknown apps and anything always running stay on.
is_launcher() {
  case "$1" in
    com.ansub.tvhome|com.android.settings|com.android.tv.settings|com.android.systemui|com.android.provision) return 1 ;;
    org.droidtv.homeintentresolver) return 1 ;;
    *setup*|*wraith*|*provision*|*systemui*|*tvcenter*|*.tv.framework*|*.tvinput*) return 1 ;;
  esac
  case " $(echo $LAUNCHERS) " in *" $1 "*) ;; *) return 1 ;; esac
  # If we can't read its flags, or it always runs, leave it on.
  flags=$(sh_tv dumpsys package "$1" 2>/dev/null | sed -n '/pkgFlags=\[/{p;q;}')
  [ -n "$flags" ] || return 1
  case "$flags" in *PERSISTENT*) return 1 ;; esac
  return 0
}

is_off() { sh_tv pm list packages -d "$1" | grep -Fqx "package:$1"; }

# Turns apps off (not uninstall). Each one is saved on the TV first, so undo.sh can always
# turn it back on. If it can't be saved, it's left on.
turn_off() {
  for p in "$@"; do
    if ! sh_tv "echo $p >> /data/local/tmp/tvhome-disabled.txt"; then
      echo "Leaving $p on: couldn't save it for undo.sh." >&2; continue
    fi
    sh_tv pm disable-user --user 0 "$p" >/dev/null 2>&1 || true
    if is_off "$p"; then turned_off="$turned_off $p"; else echo "Couldn't turn $p off." >&2; fi
  done
  # Android saves this a few seconds later. Restarting before then can undo it.
  echo "Saving the change on the TV, this takes 15 seconds…"
  sleep 15
  sh_tv cmd package set-home-activity "$ME" >/dev/null 2>&1 || true
}

# Google TV's setup app. It's handled on its own below.
WRAITH=com.google.android.tungsten.setupwraith
LAUNCHERX=com.google.android.apps.tv.launcherx
turned_off=""

# Google TV (Chromecast with Google TV and many newer TVs): turning its home screen off has left
# some of these stuck restarting, and over Wireless debugging the connection can drop before
# anything can be put back. So on Google TV nothing is turned off unless you ask with GOOGLE_TV=1.
installed() { sh_tv pm list packages "$1" 2>/dev/null | grep -Fqx "package:$1"; }
google_tv=
# Google TV's own home screen is what makes it Google TV. Android TV has the setup app too.
if installed "$LAUNCHERX"; then google_tv=1; fi
may_turn_off=1
if [ -n "$google_tv" ] && [ "$GOOGLE_TV" != 1 ]; then
  may_turn_off=
  if [ "$(current_home)" != "$ME" ]; then
    echo "This is a Google TV, so its own home screen stays on."
    echo "Turning it off has left some Google TVs (like Chromecast) stuck restarting."
    echo "The new home screen is installed, but Home keeps opening Google TV's. The cleanup still works."
    echo "Only if you can reconnect to this TV over USB or port 5555, run again with GOOGLE_TV=1."
  fi
fi
home_apps() { sh_tv cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME 2>/dev/null \
  | grep / | sed 's|/.*||; s/^ *//' | sort -u; }

# Most TVs' own launchers still win when you press Home. The fix is to turn them off.
if [ -n "$may_turn_off" ] && [ "$(current_home)" != "$ME" ]; then
  others=""
  for p in $(home_apps); do
    if is_launcher "$p"; then others="$others $p"; continue; fi
    case "$p" in com.ansub.tvhome|com.android.settings|com.android.tv.settings|"$WRAITH") ;; *) echo "Leaving $p on: it may be needed for your TV to start." ;; esac
  done
  others=$(echo $others | tr ' ' '\n')
  if [ -n "$others" ]; then
    echo "Your TV's own home screen keeps taking over:"
    echo "$others" | sed 's/^/  /'
    answer=${YES:+y}
    if [ -z "$answer" ]; then
      printf "Turn it off so Home opens your new home screen? You can undo this with undo.sh. [y/N] "
      read answer </dev/tty || answer=n
    fi
    case "$answer" in
      y|Y|yes) turn_off $others ;;
      *) echo "Left it on. Your TV may keep opening its own home screen." ;;
    esac
  fi
fi

# On some Google TVs (like Sony BRAVIA) the setup app wins Home once Google TV's home screen
# is off. It's only offered if Home opens exactly that app, Google TV's home screen is already
# off, the TV has finished its first setup, and the system doesn't keep it always running.
# YES=1 doesn't cover it: it needs its own answer, or YES_SETUP=1.
# Android erases the Wi-Fi networks an app saved when that app is turned off. Google TV's setup
# app often saved the network during first setup ("cname" in the Wi-Fi service's saved list).
# Without the "Wi-Fi is" line the list wasn't read, and a timed-out dump may have stopped before
# it, so in both cases assume it did.
saved_wifi() {
  _wifi=$(sh_tv "dumpsys wifi | grep -o -E 'cname=[^ ]*|^Wi-Fi is [a-z]+|DUMP TIMEOUT'" 2>/dev/null) || true
  printf '%s\n' "$_wifi" | grep -q '^Wi-Fi is ' || return 0
  ! printf '%s\n' "$_wifi" | grep -q 'DUMP TIMEOUT' || return 0
  printf '%s\n' "$_wifi" | grep -Fqx "cname=$1"
}
off_list=$(sh_tv pm list packages -d "$LAUNCHERX" 2>/dev/null) || off_list=
if [ -n "$may_turn_off" ] && [ "$(current_home | sed 's|/.*||')" = "$WRAITH" ] \
    && printf '%s\n' "$off_list" | grep -Fqx "package:$LAUNCHERX"; then
  flags=$(sh_tv dumpsys package "$WRAITH" 2>/dev/null | sed -n '/pkgFlags=\[/{p;q;}')
  [ -n "$flags" ] || flags=PERSISTENT
  if [ "$(sh_tv settings get global device_provisioned)" != 1 ] || [ "$(sh_tv settings get secure user_setup_complete)" != 1 ]; then
    echo "Leaving $WRAITH on: your TV hasn't finished its first setup."
  elif saved_wifi "$WRAITH"; then
    echo "Leaving $WRAITH on: it saved your Wi-Fi network, and Android erases the networks an app saved when it's turned off."
    echo "To fix it, on the TV forget your network (Settings > Network & Internet), join it again, then run this again."
  else case "$flags" in
    *PERSISTENT*) echo "Leaving $WRAITH on: it may be needed for your TV to start." ;;
    *)
      echo "Google TV's setup app ($WRAITH) is taking over Home."
      echo "Turning it off fixed this on a Sony BRAVIA, but it hasn't been tested on every TV."
      echo "If anything goes wrong, undo.sh turns it back on."
      if [ "$YES_SETUP" = 1 ]; then answer=y
      elif [ -n "$YES" ]; then answer=n
      else
        printf "Turn off the setup app too? [y/N] "
        read answer </dev/tty || answer=n
      fi
      case "$answer" in
        y|Y|yes) turn_off "$WRAITH" ;;
        *) echo "Left it on. Your TV may keep opening its setup app when you press Home. To turn it off later, run this again with YES_SETUP=1." ;;
      esac ;;
  esac; fi
fi

# If Home still doesn't open us, what we turned off only left the TV without its home screen.
# On Google TV the setup app's recovery screen then keeps restarting, and after a restart some
# TVs never get past the logo (#14, #16). So turn it all back on before leaving.
reverted=
winner=$(current_home)
# No answer at all means the TV is gone (over Wireless debugging the connection can drop once the
# setup app is off), not that Home opens something else. Say so, instead of a Home that wasn't checked.
[ -n "$winner" ] || [ "$(adb -s "$TV" get-state 2>/dev/null)" = device ] || {
  echo "Lost the connection to $TV before it could be checked that Home opens this home screen." >&2
  echo "Reconnect over USB or port 5555 and run install.sh again. If the TV is stuck, undo.sh turns everything back on." >&2
  exit 1; }
home_ok=
if home_opens_me "$winner"; then home_ok=1
else
  case "$winner" in
    org.droidtv.homeintentresolver/*)
      echo "Philips' Home router did not bring this home screen to the front (or it couldn't be checked)."
      echo "Leaving org.droidtv.homeintentresolver and the TV's input/remote services on."
      echo "See the Philips note in README.md for the Home diagnostics to send us." ;;
  esac
fi
# A failed Philips probe must also recover launchers left off by an earlier install.
# Keep other saved apps off, and leave recovery on other TVs unchanged.
revert_apps=$turned_off
if [ -z "$home_ok" ] && [ "${winner%%/*}" = org.droidtv.homeintentresolver ]; then
  saved=$(sh_tv "if [ -e /data/local/tmp/tvhome-disabled.txt ]; then cat /data/local/tmp/tvhome-disabled.txt; fi" 2>/dev/null) || {
    saved=
    echo "Couldn't read the saved launcher list. Run undo.sh." >&2
  }
  for p in $LAUNCHERS; do
    if printf '%s\n' "$saved" | grep -Fqx "$p"; then
      case " $revert_apps " in *" $p "*) ;; *) revert_apps="$revert_apps $p" ;; esac
    fi
  done
fi
if [ -n "$revert_apps" ] && [ -z "$home_ok" ]; then
  revert_failed=
  for p in $revert_apps; do
    sh_tv pm enable "$p" >/dev/null 2>&1 || true
    # Only forget an app once the TV says it's on. If adb fails, keep it on undo.sh's list.
    if ! state=$(sh_tv pm list packages -d "$p" 2>/dev/null); then
      echo "Couldn't check that $p is back on. Run undo.sh." >&2; revert_failed=1; continue
    elif printf '%s\n' "$state" | grep -Fqx "package:$p"; then
      echo "Couldn't turn $p back on. Run undo.sh." >&2; revert_failed=1; continue
    fi
    sh_tv "sed -i '/^$p\$/d' /data/local/tmp/tvhome-disabled.txt" \
      || echo "Couldn't update the undo list for $p. undo.sh will just turn it on again." >&2
    # Google TV's home screen can come back without its notification access (#16).
    [ "$p" = "$LAUNCHERX" ] && sh_tv cmd notification allow_listener \
      "$LAUNCHERX/.coreservices.notificationlistener.TvNotificationListenerService" >/dev/null 2>&1 || true
  done
  reverted=1
  if [ -n "$revert_failed" ]; then
    echo "Home opened $winner instead of this home screen. Some apps couldn't be turned back on: run undo.sh."
  else
    echo "Home opened $winner instead of this home screen, so what was turned off is back on."
  fi
fi

adb -s "$TV" shell input keyevent KEYCODE_HOME
if [ -n "$home_ok" ]; then
  echo "Done. Press Home on your remote to see it."
  case "$winner" in
    org.droidtv.homeintentresolver/*)
      echo "Restart the TV once to check it starts on the new home screen; if it doesn't, run undo.sh over USB or port 5555." ;;
  esac
elif [ -n "$reverted" ]; then
  echo "Installed, but your TV's own home screen still opens when you press Home."
elif [ "${winner%%/*}" = org.droidtv.homeintentresolver ]; then
  echo "Home didn't reach the new home screen through Philips' Home router; run undo.sh to turn the TV's own home screen back on."
else
  echo "Installed, but your TV still opens its own home screen. If it asks which home screen to use, pick \"Home\" and choose Always."
fi

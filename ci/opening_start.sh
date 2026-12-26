#!/usr/bin/env bash
# Temporary: repeats the journey's opening steps (install, full play, stop, relaunch) and says how each relaunch went.
set -uo pipefail
ADB=adb; PKG=com.vyrk.tv; OUT=/tmp/o; TRACE=/tmp/t; STEP=0; FAILURES=0; mkdir -p $OUT
source "$(dirname "$0")/lib.sh"
adb_run wait-for-device
for _ in $(seq 1 60); do [[ "$(adbs getprop sys.boot_completed)" == 1 ]] && break; sleep 2; done
for _ in $(seq 1 30); do adbs pm path android >/dev/null 2>&1 && break; sleep 2; done
ev() { local o; o=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true); printf '%s\n' "$o" | grep 'intro:' || true; }
until_ev() { local d=$((SECONDS + $2)); while (( SECONDS < d )); do [[ "$(ev)" =~ $1 ]] && return 0; sleep 0.1; done; return 1; }
enable_traces
# Both builds on this one machine, in the order A B B A B A A B (odd shards) or its mirror.
order=(v80 v81 v81 v80 v81 v80 v80 v81); (( SHARD % 2 )) || order=(v81 v80 v80 v81 v80 v81 v81 v80)
ms() { ev | grep -E "$1" | head -n 1 | awk '{split($2,a,":"); printf "%d", (a[1]*3600+a[2]*60+a[3])*1000}'; }
for n in 1 2 3 4 5 6 7 8; do
  BUILD=${order[$((n - 1))]}; APK=$(ls dist/$BUILD/*-universal.apk)
  adb_run uninstall $PKG >/dev/null 2>&1; adb_run install -r "$APK" >/dev/null; adbs pm clear $PKG >/dev/null
  adbs settings put global animator_duration_scale 4
  adb_run logcat -c; adbs am start -n $PKG/.MainActivity >/dev/null
  if until_ev 'intro: (first frame|end|off)' 20; then for i in 1 2 3 4; do shot full >/dev/null; sleep 1; done; until_ev 'intro: end' 16; fi
  echo "[open] $BUILD #$n full: $(ev | sed 's/.*intro: //' | tr '\n' ';')"
  adbs am force-stop $PKG
  c=$(adb_run logcat -c 2>&1); t0=$(date +%s%N); a=$(adbs am start -n $PKG/.MainActivity 2>&1 | tr '\n' ' ')
  if until_ev 'intro: first frame' 20; then r=OK; else r=FAILED; fi
  echo "[open] $BUILD #$n relaunch $r $(( $(ms "intro: (first frame|end)") - $(ms "intro: start") ))ms: $(ev | sed 's/.*intro: //' | tr '\n' ';') clear='$c' start='$a' load=$(cut -d' ' -f1 /proc/loadavg)"
  if [[ $r == FAILED ]]; then
    o=$(adb_run logcat -d -v time 2>/dev/null || true)
    printf '%s\n' "$o" | grep -E 'VyrkEvent|VyrkIntro|ANR in|AndroidRuntime|EGL|BLASTBufferQueue|SurfaceView|Choreographer|ActivityTaskManager|ActivityManager.*vyrk|Displayed|lowmemory|Skipped' | head -n 60 | cut -c1-220 | sed 's/^/[open]   /'
  fi
  adbs am force-stop $PKG; adbs settings put global animator_duration_scale 0
done
exit 0

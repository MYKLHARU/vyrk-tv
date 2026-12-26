#!/usr/bin/env bash
# VYRK emulator journey: drives the real app on an Android TV emulator with remote keys only.
# Writes screenshots, a per-key focus trace and logcat to $OUT. Fails if focus is ever lost,
# leaves the app, or an expected screen isn't reached.
#
# Env: ADB (default adb), APK (APK to install), OUT (default ci/out/e2e),
#      ADDON_LOG (test add-on request log, to verify the fail-over).
set -euo pipefail

ADB=${ADB:-adb}
PKG=com.vyrk.tv
OUT=${OUT:-ci/out/e2e}
APK=${APK:-}
ADDON_URL="http://10.0.2.2:${ADDON_PORT:-7000}/manifest.json"
ADDON_LOG=${ADDON_LOG:-}
mkdir -p "$OUT"
TRACE="$OUT/focus-trace.txt"
: > "$TRACE"
STEP=0
FAILURES=0

source "$(dirname "$0")/lib.sh"

diagnostics_on_exit() {
  local ci_exitcode=$?
  trap - EXIT
  if (( ci_exitcode != 0 )); then
    log "journey exited with $ci_exitcode; collecting bounded diagnostics"
    timeout --kill-after=2s 15s "$ADB" logcat -d > "$OUT/logcat-failure.txt" 2>&1 || true
    # The app's last steps and any crash, here in the job log (artifacts aren't always reachable).
    grep -E 'VyrkEvent|AndroidRuntime|ANR in' "$OUT/logcat-failure.txt" | tail -n 25 | sed 's/^/[e2e]   /' || true
    timeout --kill-after=2s 10s "$ADB" shell dumpsys activity activities > "$OUT/activity-failure.txt" 2>&1 || true
    timeout --kill-after=2s 10s "$ADB" exec-out screencap -p > "$OUT/failure.png" 2>/dev/null || true
  fi
  exit "$ci_exitcode"
}
trap diagnostics_on_exit EXIT

# ---------------------------------------------------------------- setup
adb_run wait-for-device
for _ in $(seq 1 60); do [[ "$(adbs getprop sys.boot_completed)" == 1 ]] && break; sleep 2; done
for _ in $(seq 1 30); do adbs pm path android >/dev/null 2>&1 && break; sleep 2; done
log "device: $(adbs getprop ro.product.model) API $(adbs getprop ro.build.version.sdk), $(adbs wm size)"
if [[ -n "$APK" ]]; then
  adb_run uninstall "$PKG" >/dev/null 2>&1 || true
  adb_run install -r "$APK"
fi
adbs pm clear "$PKG" >/dev/null || true
enable_traces

# ---------------------------------------------------------------- the opening (first half only)
# CI runs with Android's animations off, which skips the opening, so switch the animator on just
# for this: it must start, play to its end, and skip on OK without that press reaching the
# welcome screen underneath (its focused button is Use without an account).
if [[ "${E2E_PART:-all}" != 2 ]]; then
  intro_events() { local o; o=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true); printf '%s\n' "$o" | grep 'intro:' || true; }
  wait_intro() {
    local deadline=$((SECONDS + $2))
    while (( SECONDS < deadline )); do [[ "$(intro_events)" == *"$1"* ]] && return 0; sleep 0.1; done
    return 1
  }
  # What the app and Android said about it, for a failure.
  intro_dump() {
    local o; o=$(adb_run logcat -d -v time 2>/dev/null || true)
    printf '%s\n' "$o" | grep -E 'VyrkEvent|VyrkIntro|ANR in|AndroidRuntime|EGL|BLASTBufferQueue|SurfaceView|Choreographer' | tail -n 25 | sed 's/^/[e2e]   /' || true
  }
  # In slow motion (the animator duration scale stretches it 4×), so the software-rendered
  # emulator's screenshots land on the moments they name and the skip lands mid-way.
  adbs settings put global animator_duration_scale 4
  adb_run logcat -c
  adbs am start -n "$PKG/.MainActivity" >/dev/null
  if wait_intro 'intro: first frame' 20; then
    t0=$SECONDS
    at() { local wait=$(( $1 - (SECONDS - t0) )); (( wait > 0 )) && sleep "$wait"; return 0; }
    # A screenshot takes the emulator about 2 s, so these land at about 1.1, 1.8, 2.9 and 3.4 s in.
    at 4; shot intro-molten-line
    at 6; shot intro-gold
    at 10; shot intro-lockup
    at 13; shot intro-dive
    if wait_intro 'intro: end' 14; then
      end=$(intro_events | grep 'intro: end' | tail -n 1 | sed 's/.*intro: //')
      if [[ "$end" == "end completed"* && "$end" != *skipped_at* ]]; then log "ok: the opening played to its end ($end)"; else fail "the opening didn't play through: $end"; fi
    else fail "the opening didn't end"; intro_dump; fi
  else
    fail "the opening didn't start"; intro_dump
  fi
  adbs am force-stop "$PKG"
  adb_run logcat -c
  adbs am start -n "$PKG/.MainActivity" >/dev/null
  if wait_intro 'intro: first frame' 20; then
    sleep 3
    adb_run shell input keyevent KEYCODE_DPAD_CENTER
    if wait_intro 'intro: end' 5; then
      end=$(intro_events | grep 'intro: end' | tail -n 1 | sed 's/.*intro: //')
      if [[ "$end" == *skipped_at* && "$(intro_events)" == *'intro: skip (key DPAD_CENTER)'* ]]; then log "ok: OK skips the opening ($end)"; else fail "OK didn't skip the opening: $end"; fi
    else fail "OK didn't skip the opening"; intro_dump; fi
    sleep 1.5
    ev=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
    if [[ "$ev" == *'guest: profile'* ]]; then fail "the press that skipped the opening reached the welcome screen"
    else log "ok: the press that skipped the opening didn't reach the screen underneath"; fi
    expect '^welcome:guest$' "after a skip, focus is on the welcome screen"
    # Coming back to VYRK (the process still running) doesn't play it again.
    adb_run logcat -c
    adb_run shell input keyevent KEYCODE_HOME
    sleep 2
    adbs am start -n "$PKG/.MainActivity" >/dev/null
    sleep 4
    if [[ "$(intro_events)" == *'intro: start'* ]]; then fail "the opening played again on coming back to VYRK"
    else log "ok: coming back to VYRK doesn't play the opening again"; fi
  else
    fail "the opening didn't start for the skip check"; intro_dump
  fi
  adbs am force-stop "$PKG"
  adbs settings put global animator_duration_scale 0
  adbs pm clear "$PKG" >/dev/null || true
fi

adb_run logcat -c
adbs am start -n "$PKG/.MainActivity" >/dev/null
sleep 8

# ---------------------------------------------------------------- first run
probe "welcome"
# First run opens straight on the Stremio QR code, with "Use without an account" focused.
expect '^welcome:guest$' "first run shows the QR code with Use without an account"
shot welcome
key KEYCODE_DPAD_CENTER 2 "use without an account"
# On a busy software-rendered emulator the first press can be dropped: if the welcome screen is
# still up after a while, press again (logged, so a real problem would still show).
if ! focus_matches '^hero:watch$' 20; then
  if [[ "$(focus_now)" == welcome:guest ]]; then log "welcome still showing; pressing again"; key KEYCODE_DPAD_CENTER 2 "use without an account (again)"; fi
  # Still stuck after the second press: say why in the log (window focus, recent keys, errors).
  if ! focus_matches '^hero:watch$' 15; then
    log "still on welcome: $(adbs dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head -n 2 | tr -s ' ' | tr '\n' ' ')"
    # The guest steps and add-on fetches (VyrkEvent) say where it stopped. Leave out the journey's
    # own focus probes (Shift presses): there are dozens and they pushed everything else out.
    o=$(adb_run logcat -d -v time 2>/dev/null || true)
    printf '%s\n' "$o" | grep -E 'VyrkFocus|VyrkEvent|AndroidRuntime|ANR in|com\.vyrk' | grep -v 'KEYCODE_SHIFT_LEFT -> ' | tail -n 30 | sed 's/^/[e2e]   /' || true
  fi
fi
wait_focus '^hero:watch$' 45
shot home-live-cinemeta

# ---------------------------------------------------------------- install the test add-on from a link
adbs am start -a android.intent.action.VIEW -d "'vyrk://install?url=http%3A%2F%2F10.0.2.2%3A${ADDON_PORT:-7000}%2Fmanifest.json'" "$PKG" >/dev/null
sleep 5
probe "install dialog"
expect '^install:confirm$' "install confirmation from link"
shot install-confirm
key KEYCODE_DPAD_CENTER 3 "install"
probe "after install"
expect '^hero:watch$' "focus back on hero after install"


# Handle only the specific recovery prompt shown by the slow software decoder.
# Exercise the real remote choice instead of letting a media shortcut bypass it.
dismiss_stall_prompt() {
  probe "current playback prompt"
  if [[ "$(focus_now)" == prompt:yes ]]; then
    adbs uiautomator dump /sdcard/stall-prompt.xml >/dev/null
    adb_run pull /sdcard/stall-prompt.xml "$OUT/stall-prompt.xml" >/dev/null
    if grep -q 'Playback keeps pausing' "$OUT/stall-prompt.xml"; then
      key KEYCODE_DPAD_RIGHT 0.5 "Keep trying on the software renderer"
      expect '^prompt:no$' "stall recovery Keep trying is reachable"
      key KEYCODE_DPAD_LEFT 0.4 "back to lower quality"
      expect '^prompt:yes$' "prompt owns Left"
      key KEYCODE_DPAD_RIGHT 0.4 "Keep trying again"
      key KEYCODE_DPAD_UP 0.4 "prompt retains focus above"
      expect '^prompt:no$' "prompt prevents focus escaping to the timeline"
      key KEYCODE_DPAD_CENTER 1 "continue the local sample"
      # The prompt can rise over a panel the journey has just opened; focus then returns to the panel.
      wait_focus '^(player|panel):' 10
    fi
  fi
}

ev_count() { adb_run logcat -d -s VyrkEvent:I 2>/dev/null | grep -c "$1" || true; }

# CI runs the journey as two halves on separate emulators (E2E_PART=1 or 2); both share the
# set-up above. Without E2E_PART the whole journey runs.
PART=${E2E_PART:-all}
if [[ $PART != 2 ]]; then

# ---------------------------------------------------------------- hold OK on the hero: title menu
longpress KEYCODE_DPAD_CENTER 2
expect '^menu:play$' "hold OK on Watch now opens the title menu"
shot hero-menu
key KEYCODE_BACK 1.5 "close the menu"
expect '^hero:watch$' "Back closes the menu and returns to Watch now"

# ---------------------------------------------------------------- a row, preview card, info page
key KEYCODE_DPAD_DOWN 2 "into first row"
expect '^poster:.*#0$' "first title of a row"
shot row-title-header
key KEYCODE_MEDIA_PLAY_PAUSE 4 "preview card"
shot preview-card
expect '^poster:' "preview never takes focus"
key KEYCODE_BACK 1.2 "close preview"
expect '^poster:' "focus stays on poster after closing preview"
key KEYCODE_DPAD_CENTER 5 "open info page"
expect '^info:play$' "info page opens with Play focused"
shot info-page
# The tabs under the hero: Down reaches the open tab (Details, for a film) and the page slides up;
# Cast & crew opens as focus reaches it, Down enters the cast row, and Back returns to Play.
key KEYCODE_DPAD_DOWN 1.4 "to the tabs"
expect '^info:tab:' "Down from the actions reaches the tabs"
shot info-tabs
if until_focus KEYCODE_DPAD_RIGHT '^info:tab:cast$' 4; then
  sleep 2
  key KEYCODE_DPAD_DOWN 1.4 "into the cast"
  if focus_matches '^info:(person|crew)#' 4; then log "ok: the cast row takes focus ($(focus_now))"; shot info-cast
  else log "warn: the cast row didn't take focus ($(focus_now))"; fi
  # Up returns to the open tab; Related and Extras, when the title has them.
  key KEYCODE_DPAD_UP 1.2 "back to the tabs"
  if until_focus KEYCODE_DPAD_RIGHT '^info:tab:related$' 2; then sleep 3; shot info-related; fi
  if until_focus KEYCODE_DPAD_RIGHT '^info:tab:extras$' 2; then sleep 1; shot info-extras; fi
else
  log "warn: no Cast & crew tab for this title (no credits)"
fi
key KEYCODE_BACK 1.6 "back to Play"
expect '^info:play$' "Back from the tabs returns to Play"

# ---------------------------------------------------------------- play: broken 4K fails over
ADDON_START=0
[[ -n "$ADDON_LOG" && -f "$ADDON_LOG" ]] && ADDON_START=$(wc -l < "$ADDON_LOG")
# The player is a new activity: wait for it to take focus rather than sampling at a fixed time.
adb_run shell input keyevent KEYCODE_DPAD_CENTER
echo "KEYCODE_DPAD_CENTER | (player starting) | $(window_now) | Play" >> "$TRACE"
wait_focus '^(player|prompt):' 30  # the stall prompt is the player's own; it is dismissed below
sleep 25
shot player
probe "player after decoder warmup"
dismiss_stall_prompt
expect '^player:' "player has focus"
if [[ -n "$ADDON_LOG" && -f "$ADDON_LOG" ]]; then
  tail -n +"$((ADDON_START + 1))" "$ADDON_LOG" > "$OUT/addon-requests-during-play.txt"
  PLAYLOG="$OUT/addon-requests-during-play.txt"
  if grep -q 'broken-2160p.mkv HTTP/1.1" 404' "$PLAYLOG" && grep -q 'sample-720p.mp4 HTTP/1.1" 20[06]' "$PLAYLOG"; then
    b=$(awk '/broken-2160p/ { print NR; exit }' "$PLAYLOG")
    r=$(awk '/GET \/stream\// { n = NR } END { print n }' "$PLAYLOG")
    s=$(awk '/sample-720p/ { print NR; exit }' "$PLAYLOG")
    if (( b < r && r < s )); then log "ok: broken 4K failed, link refreshed, fell over to 720p"; else fail "fail-over order wrong (broken=$b refresh=$r sample=$s)"; fi
  else
    fail "fail-over not seen in add-on log"
  fi
fi

key KEYCODE_DPAD_DOWN 1.5 "show controls"
shot player-controls
# The slow software decoder can raise the stall prompt again at any point; it owns the remote, so
# CC would not reach the player while it is up.
dismiss_stall_prompt
key KEYCODE_CAPTIONS 2 "CC opens Audio & subtitles"
# The CI emulator can be slow to give the panel window focus: wait, and press CC once more if it never opened.
for _ in 1 2 3 4 5; do
  [[ "$(focus_now)" =~ ^panel: ]] && break
  if [[ "$(focus_now)" == prompt:yes ]]; then
    dismiss_stall_prompt
    # CC may have opened the panel just before the prompt rose over it: pressing CC again is only
    # for when it did not.
    [[ "$(focus_now)" =~ ^panel: ]] && break
    key KEYCODE_CAPTIONS 2 "CC after the stall prompt"; continue
  fi
  probe "panel" >/dev/null 2>&1 || true; sleep 1
done
[[ "$(focus_now)" =~ ^panel: ]] || key KEYCODE_CAPTIONS 3 "CC again"
expect '^panel:' "Audio & subtitles panel"
shot audio-subtitles
key KEYCODE_BACK 1.2 "close panel"
# A stall prompt that came due while the panel was open rises once it closes (by design): answer it.
[[ "$(focus_now)" == prompt:yes ]] && dismiss_stall_prompt
expect '^player:' "Back closes the panel and stays in the player"
back_from_player expect_title
probe "home after playback"
shot home-after-playback

# ---------------------------------------------------------------- Continue Watching + restart restore
until_focus KEYCODE_DPAD_UP '^hero:watch$' 6 || true
key KEYCODE_DPAD_DOWN 2 "to Continue Watching"
expect '^poster:cw#0$' "Continue Watching row is first"
shot continue-watching
adbs am force-stop "$PKG"
sleep 2
adb_run logcat -c
adbs am start -n "$PKG/.MainActivity" >/dev/null
sleep 12
wait_focus '^poster:cw#0$' 30
probe "after restart"
expect '^poster:cw#0$' "focus restored to the Continue Watching poster after restart"
shot restored-after-restart

# ---------------------------------------------------------------- Remove from Continue Watching
longpress KEYCODE_DPAD_CENTER 2
probe "item menu"
expect '^menu:play$' "item menu opens on Play"
shot item-menu
key KEYCODE_DPAD_DOWN 1.0
expect '^menu:remove_cw$' "Remove from Continue Watching directly under Play"
key KEYCODE_DPAD_CENTER 1.0 "remove"
shot removed-toast
sleep 1
probe "after remove"
expect '^hero:watch$' "focus lands on the hero when the row empties"
adb_run shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
adb_run pull /sdcard/ui.xml "$OUT/ui-after-remove.xml" >/dev/null 2>&1 || true
if grep -qE 'content-desc="[^"]*, [0-9]+%' "$OUT/ui-after-remove.xml" 2>/dev/null; then
  fail "a poster still shows a progress percentage after removal"
else
  log "ok: no poster shows progress after removal"
fi
key KEYCODE_DPAD_DOWN 1.5
if [[ "$(focus_now)" == poster:cw* ]]; then fail "Continue Watching row still present"; else log "ok: Continue Watching row is gone"; fi

# ---------------------------------------------------------------- categories keep their place
until_focus KEYCODE_DPAD_DOWN '^poster:' 4
key KEYCODE_DPAD_RIGHT 1.0; key KEYCODE_DPAD_RIGHT 1.2
KEEP=$(focus_now); log "selected on Home: $KEEP"
key KEYCODE_BACK 1.5 "to the tab strip"
expect '^tab:home$' "Back from a row goes to the tab strip"
key KEYCODE_DPAD_RIGHT 1.5 "Movies"; key KEYCODE_DPAD_LEFT 1.5 "Home again"
key KEYCODE_DPAD_DOWN 2.5 "back into Home"
[[ "$(focus_now)" == 'browse:mode' ]] && key KEYCODE_DPAD_DOWN 1 "past mode switch"
wait_focus "^$KEEP\$" 15
if [[ "$(focus_now)" == "$KEEP" ]]; then log "ok: Home kept the selected title across a tab switch ($KEEP)"; else fail "Home lost its place: expected '$KEEP', focus is '$(focus_now)'"; fi

# ---------------------------------------------------------------- tour every tab
until_focus KEYCODE_DPAD_UP '^tab:home$' 8
for t in movies series discover library; do
  until_focus KEYCODE_DPAD_RIGHT "^tab:$t\$" 3 && {
    sleep 3; shot "tab-$t"; key KEYCODE_DPAD_DOWN 2 "into $t"
    [[ "$(focus_now)" == 'browse:mode' ]] && key KEYCODE_DPAD_DOWN 1 "past mode switch"
    probe "$t content"
    # The featured row is there on the first visit, without scrolling or a second visit.
    [[ $t == movies || $t == series ]] && expect '^hero:watch$' "$t opens with its featured row"
    until_focus KEYCODE_DPAD_UP "^tab:$t\$" 6
  }
done

# ---------------------------------------------------------------- search "matrix"
until_focus KEYCODE_DPAD_RIGHT '^nav:search$' 4
key KEYCODE_DPAD_CENTER 2 "open search"
expect '^key:q$' "keyboard takes focus on open"
KB_ROW=0; KB_COL=0
for ch in m a t r i x; do type_letter "$ch"; done
sleep 6
shot search-matrix
key KEYCODE_BACK 1.5 "leave search"
# "Search for … on VYRK" (Assistant / system search) opens Search with the words.
adbs am start -a android.intent.action.SEARCH --es query bunny -n "$PKG/.MainActivity" >/dev/null
sleep 3
expect '^key:q$' "a search intent opens Search"
key KEYCODE_BACK 1.5 "leave search"
# Media-card cases from the test add-on (see test_addon.py, "fixture"): long titles with no poster
# or no logo, a real IMDb 0.0, a kitsu title's add-on score that isn't IMDb's (hidden), a wide picture
# on a portrait card, and a card with no facts. For review in the screenshots.
adbs am start -a android.intent.action.SEARCH --es query fixture -n "$PKG/.MainActivity" >/dev/null
sleep 8
shot search-card-cases
key KEYCODE_BACK 1.5 "leave search"

# ---------------------------------------------------------------- every settings group
# Settings is the gear at the right of the bar (no profiles).
until_focus KEYCODE_DPAD_RIGHT '^nav:settings$' 6
key KEYCODE_DPAD_CENTER 2 "open settings"
expect '^settings:profile$' "settings opens on the first group"
shot settings-profile
# Controls sit on the right: Right must still enter at the top row (Default tab), not at Hidden tabs.
key KEYCODE_DPAD_RIGHT 1.2 "into Profile & appearance"
expect '^set:default_tab:0$' "Right enters Profile & appearance at its first row"
key KEYCODE_DPAD_LEFT 1.2 "back to the groups"
expect '^settings:profile$' "Left from the first row returns to its group"
for g in streams picture languages subtitles previews addons about; do
  key KEYCODE_DPAD_DOWN 1.2 "group $g"
  expect "^settings:$g\$" "settings group $g"
  shot "settings-$g"
done
# Right enters a group at its top; Left from any setting returns to that group's entry. Left used
# to land on whichever entry was level with the setting, which opened another group.
until_focus KEYCODE_DPAD_UP '^settings:picture$' 8
key KEYCODE_DPAD_RIGHT 1.2 "into Picture & sound"
expect '^set:ui_size:0$' "Right from a group enters its first setting"
for _ in 1 2 3 4 5; do key KEYCODE_DPAD_DOWN 0.8; done
probe "low in Picture & sound"
key KEYCODE_DPAD_LEFT 1.2 "back to the groups"
expect '^settings:picture$' "Left from a lower setting returns to its own group"
# Add-ons live in Settings now (no Add-ons tab).
until_focus KEYCODE_DPAD_DOWN '^settings:addons$' 6
key KEYCODE_DPAD_RIGHT 1.2 "into Add-ons"
expect '^addons:install_url$' "Settings › Add-ons opens on Install from URL"
until_focus KEYCODE_DPAD_DOWN '^addon:[0-9]+:' 4 && shot settings-addons-list
key KEYCODE_DPAD_LEFT 1.2; key KEYCODE_DPAD_LEFT 1.2; key KEYCODE_DPAD_LEFT 1.2
expect '^settings:addons$' "Left from an add-on returns to the Add-ons group"
key KEYCODE_BACK 1.5 "back to tabs"

# ---------------------------------------------------------------- instant start
# The title page gets the source ready (the broken 4K answers 404, so the 720p file is cached),
# and the player then reads its start from the cache: first_frame says how many bytes came from it.
READY_BEFORE=$(ev_count 'instant_start ready')
FRAMES_BEFORE=$(ev_count 'first_frame exo')
adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=movie&id=tt1254207'" "$PKG" >/dev/null
sleep 6
wait_focus '^info:play$' 15
for _ in $(seq 1 20); do [ "$(ev_count 'instant_start ready')" -gt "$READY_BEFORE" ] && break; sleep 2; done
if [ "$(ev_count 'instant_start ready')" -gt "$READY_BEFORE" ]; then
  log "ok: instant start got the source ready on the title page"
  key KEYCODE_DPAD_CENTER 2 "play (instant start)"
  for _ in $(seq 1 30); do [ "$(ev_count 'first_frame exo')" -gt "$FRAMES_BEFORE" ] && break; sleep 2; done
  CACHED=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null | grep 'first_frame exo' | tail -n 1 | sed -n 's/.*cached=\([0-9]*\).*/\1/p')
  if [ "${CACHED:-0}" -gt 0 ]; then log "ok: the player started from instant start's cache ($CACHED bytes)"
  else fail "the player read nothing from instant start's cache (cached=${CACHED:-none})"; fi
  back_from_player
else
  fail "instant start never got a source ready"
  adb_run logcat -d 2>/dev/null | grep -iE 'instant|VyrkEvent' | tail -n 30 || true
  key KEYCODE_BACK 1.5 "leave the title page"
fi

# ---------------------------------------------------------------- the backup player (mpv)
# Settings › Picture & sound › Backup player › Always, then play: the broken 4K fails in mpv and the
# 720p file plays in mpv. Proves libmpv loads, draws on the PlayerView's surface and reports a frame.
until_focus KEYCODE_DPAD_RIGHT '^nav:settings$' 6
key KEYCODE_DPAD_CENTER 2 "open settings"
until_focus KEYCODE_DPAD_DOWN '^settings:picture$' 6
key KEYCODE_DPAD_RIGHT 1.2 "into Picture & sound"
if until_focus KEYCODE_DPAD_DOWN '^set:backup_player:' 16 && until_focus KEYCODE_DPAD_RIGHT '^set:backup_player:1$' 3; then
  key KEYCODE_DPAD_CENTER 1.2 "Backup player: Always"
  shot settings-backup-player
  adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=movie&id=tt1254207'" "$PKG" >/dev/null
  sleep 8
  wait_focus '^info:play$' 15
  key KEYCODE_DPAD_CENTER 2 "play in mpv"
  MPV_EV=""
  for _ in $(seq 1 30); do
    MPV_EV=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
    printf '%s\n' "$MPV_EV" | grep -q 'first_frame mpv' && break
    sleep 2
  done
  shot player-mpv
  if printf '%s\n' "$MPV_EV" | grep -q 'first_frame mpv'; then log "ok: the backup player (mpv) played the 720p file"
  else fail "mpv never showed a frame ($(printf '%s\n' "$MPV_EV" | grep -E 'backup_player|first_frame|play_start' | tr '\n' ' '))"
    adb_run logcat -d 2>/dev/null | grep -iE 'mpv|vyrk' | tail -n 60 || true; fi
  back_from_player
fi

# ---------------------------------------------------------------- the playback report
# Settings › About › Send a playback report shows a QR code (the report packed into a link).
# Find the settings groups from wherever the mpv check left focus (a setting, the title page, the tabs).
for _ in 1 2 3 4 5; do
  F=$(focus_now); log "report check: focus is '$F'"
  case "$F" in
    settings:*) break ;;
    set:*) key KEYCODE_DPAD_LEFT 1.2 "back to the groups" ;;
    nav:settings) key KEYCODE_DPAD_CENTER 2 "open settings" ;;
    nav:*) for k in KEYCODE_DPAD_RIGHT KEYCODE_DPAD_LEFT; do
             for _ in 1 2 3 4 5 6 7 8; do [[ "$(focus_now)" == nav:settings ]] && break 2; key "$k" 1.1 "towards Settings"; done
           done ;;
    *) key KEYCODE_BACK 1.5 "back towards the tabs" ;;
  esac
done
until_focus KEYCODE_DPAD_DOWN '^settings:about$' 10
key KEYCODE_DPAD_RIGHT 1.2 "into About"
if until_focus KEYCODE_DPAD_DOWN '^about:(notices|diagnostics|report)$' 14 && until_focus KEYCODE_DPAD_RIGHT '^about:report$' 3; then
  key KEYCODE_DPAD_CENTER 2 "playback report"
  shot settings-playback-report
  log "ok: the playback report QR code opened"
else fail "no Send a playback report button"; fi

fi # end of part 1

if [[ $PART != 1 ]]; then

# ---------------------------------------------------------------- skip intro, timeline and chapters
# Game of Thrones S1E1: IntroDB has its intro at 437-531 s (needs a sample of 10 minutes or more).
adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=series&id=tt0944947'" "$PKG" >/dev/null
sleep 7
probe "series info"
expect '^info:play$' "vyrk://open opens the series info page"
shot info-series
# A series opens on its Episodes tab: Down from the actions reaches it, Down again the seasons, and
# Back returns to Play.
key KEYCODE_DPAD_DOWN 1.4 "to the tabs"
expect '^info:tab:episodes$' "series open on their Episodes tab"
key KEYCODE_DPAD_DOWN 1.4 "into the seasons"
expect '^season:' "Down from the tabs reaches the seasons"
shot info-series-page-two
key KEYCODE_BACK 1.6 "back to Play"
expect '^info:play$' "Back from the tabs returns to Play"
adb_run shell input keyevent KEYCODE_DPAD_CENTER
wait_focus '^(player|prompt):' 40
sleep 12
dismiss_stall_prompt
for _ in $(seq 1 15); do adb_run shell input keyevent KEYCODE_MEDIA_FAST_FORWARD; sleep 0.4; done
sleep 7
shot skip-intro-pill
EVENTS=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
# IntroDB is an external service: report, but don't fail the build on its availability.
if printf '%s\n' "$EVENTS" | grep -q 'skip_offered INTRO'; then log "ok: Skip intro offered from IntroDB timings"
else log "warn: Skip intro not seen ($(printf '%s\n' "$EVENTS" | grep -o 'introdb_segments [0-9]*' | tail -n 1 || echo 'no IntroDB answer'))"; fi
dismiss_stall_prompt
# Up from the controls focuses the timeline; Left/Right scrub; Up enters chapter mode; OK seeks.
TIMELINE_AT=none
timeline_seek() {
  key KEYCODE_DPAD_DOWN 1.5 "show controls"
  key KEYCODE_DPAD_UP 1.2 "to timeline"
  TIMELINE_AT=$(focus_now)
  [[ "$TIMELINE_AT" == player:timeline ]] || return 1
  key KEYCODE_DPAD_RIGHT 0.4 "scrub"; key KEYCODE_DPAD_RIGHT 0.4
  [[ ${1:-} == shots ]] && shot timeline-scrub
  key KEYCODE_DPAD_UP 1.0 "chapter mode"
  [[ ${1:-} == shots ]] && shot timeline-chapters
  key KEYCODE_DPAD_CENTER 2 "seek"
  [[ "$(focus_now)" == player:timeline ]]
}
# The stall prompt can rise at any point in this sequence on the slow software decoder and take the
# keys meant for the timeline (it waits out a scrub, then appears after the seek). It is asked once
# per source: close it if it is up and run the sequence once more.
if ! timeline_seek shots; then
  log "timeline sequence interrupted at '$(focus_now)' (stall prompt events: $(adb_run logcat -d -s VyrkEvent:I 2>/dev/null | grep -c stall_prompt || true)); trying once more"
  dismiss_stall_prompt
  timeline_seek || true
fi
# The sample is ten minutes long and this episode is an hour: on a slow emulator it can run out
# during these checks, and VYRK then (correctly) stops with "stream may be incomplete".
if [[ "$TIMELINE_AT" == player:incomplete_* || "$(focus_now)" == player:incomplete_* ]]; then
  log "warn: the sample ran out before the timeline checks (slow emulator); skipped them"
else
  if [[ "$TIMELINE_AT" == player:timeline ]]; then log "ok: timeline takes focus above the controls ($TIMELINE_AT)"
  else fail "timeline takes focus above the controls: focus is '$TIMELINE_AT'"; fi
  expect '^player:timeline$' "focus stays on the timeline after seeking"
fi

# Use local, deterministic episode metadata for both the short and full-file scenarios.
back_from_player
open_fixture() {
  adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=series&id=$1'" "$PKG" >/dev/null
  sleep 4
  probe "fixture info"
  expect '^info:play$' "fixture opens on Play"
  key KEYCODE_DPAD_CENTER 4 "play fixture"
  wait_focus '^(player|prompt):' 40
  sleep 4
}
seek_to_sample_end() {
  # The stall prompt owns the remote: if it comes up during the seek, close it and seek again.
  for _ in 1 2 3; do
    dismiss_stall_prompt
    for _ in $(seq 1 22); do
      adb_run shell input keyevent KEYCODE_MEDIA_FAST_FORWARD
      sleep 0.4
    done
    sleep 3
    [[ "$(focus_now)" == prompt:yes ]] || break
  done
}

# A ten-minute file presented as a 45-minute episode must stop with recovery choices.
open_fixture vyrk-short
adb_run logcat -c
seek_to_sample_end
wait_focus '^player:incomplete_switch$' 15
shot short-stream-recovery
EV=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
if printf '%s\n' "$EV" | grep -q 'play_start vyrk-short:1:2'; then fail "short stream advanced automatically"; fi
key KEYCODE_DPAD_RIGHT 0.8 "Retry"
expect '^player:incomplete_retry$' "Retry is reachable"
key KEYCODE_DPAD_CENTER 3 "retry short source from the beginning"
EV=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
if printf '%s\n' "$EV" | grep -q 'play_start vyrk-short:1:1 0'; then log "ok: Retry starts at zero"; else fail "Retry did not restart at zero"; fi
seek_to_sample_end
wait_focus '^player:incomplete_switch$' 15
key KEYCODE_DPAD_CENTER 1.5 "Switch stream"
wait_focus '^source:org.vyrk.testaddon:' 10
shot short-stream-sources
expect '^source:org.vyrk.testaddon:1$' "full alternative is offered before the short source"
key KEYCODE_BACK 1.0 "back to recovery choices"
wait_focus '^player:incomplete_switch$' 10
key KEYCODE_DPAD_RIGHT 0.5
key KEYCODE_DPAD_RIGHT 0.5
expect '^player:incomplete_next$' "manual Next episode is reachable"
key KEYCODE_DPAD_CENTER 4 "manual next episode"
EV=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
if printf '%s\n' "$EV" | grep -q 'play_start vyrk-short:1:2 0'; then log "ok: manual Next starts at zero"; else fail "manual Next did not start episode two"; fi
seek_to_sample_end
wait_focus '^player:incomplete_switch$' 15
key KEYCODE_DPAD_CENTER 1.5 "Switch stream on episode two"
wait_focus '^source:org.vyrk.testaddon:1$' 10
key KEYCODE_DPAD_CENTER 4 "play full alternate"
key KEYCODE_DPAD_DOWN 0.8 "show full alternate controls"
expect '^player:play_pause$' "Switch stream recovers normal playback"
shot full-alternate-playing
back_from_player

# The same ten-minute file with a ten-minute episode runtime must still autoplay S1E2 at zero.
open_fixture vyrk-full
adb_run logcat -c
seek_to_sample_end
NEXT_START=""
for _ in $(seq 1 25); do
  EV=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
  NEXT_START=$(printf '%s\n' "$EV" | grep -o 'play_start vyrk-full:1:2 [0-9]*' | tail -n 1 || true)
  [[ -n "$NEXT_START" ]] && break
  sleep 1
done
if [[ -z "$NEXT_START" ]]; then fail "the full fixture never autoplayed episode two"
elif (( ${NEXT_START##* } < 5000 )); then log "ok: full episode autoplays next at ${NEXT_START##* } ms"
else fail "next episode started at ${NEXT_START##* } ms"; fi
shot full-stream-next-episode
back_from_player

# Upcoming Episodes: that show is in Continue Watching and has an episode tomorrow, so Home shows it
# in the row below; holding OK › Hide row takes the row away.
to_home_tab() {
  for _ in $(seq 1 10); do [[ "$(focus_now)" =~ ^(tab|nav): ]] && break; key KEYCODE_DPAD_UP 1 "up to the tabs"; done
  for _ in $(seq 1 8); do [[ "$(focus_now)" == tab:home ]] && return 0; key KEYCODE_DPAD_LEFT 1.1 "to the Home tab"; done
  expect '^tab:home$' "the Home tab"
}
to_home_tab
sleep 3
for _ in 1 2 3 4; do [[ "$(focus_now)" == poster:cw#* ]] && break; key KEYCODE_DPAD_DOWN 1.5 "to Continue Watching"; done
expect '^poster:cw#' "Continue Watching comes before Upcoming Episodes"
key KEYCODE_DPAD_DOWN 2 "to Upcoming Episodes"
if focus_matches '^poster:upcoming#0$' 10; then
  log "ok: Upcoming Episodes is the row under Continue Watching"
  shot upcoming-episodes
  adbs uiautomator dump /sdcard/upcoming.xml >/dev/null
  adb_run pull /sdcard/upcoming.xml "$OUT/upcoming.xml" >/dev/null || true
  if grep -q 'content-desc="VYRK Playback Fixture[^"]*, Tomorrow, S1 E3"' "$OUT/upcoming.xml"; then log "ok: its card says the next episode airs tomorrow"
  else fail "the upcoming card doesn't say Tomorrow, S1 E3"; fi
  longpress KEYCODE_DPAD_CENTER 2
  if until_focus KEYCODE_DPAD_DOWN '^menu:hide_row$' 8; then
    key KEYCODE_DPAD_CENTER 2.5 "hide Upcoming Episodes"
    shot upcoming-hidden
    adbs uiautomator dump /sdcard/upcoming.xml >/dev/null
    adb_run pull /sdcard/upcoming.xml "$OUT/upcoming-hidden.xml" >/dev/null || true
    if grep -q 'Upcoming Episodes' "$OUT/upcoming-hidden.xml"; then fail "Hide row left Upcoming Episodes on Home"
    else log "ok: Hide row removes Upcoming Episodes (focus: $(focus_now))"; fi
  fi
else fail "no Upcoming Episodes row under Continue Watching (focus: $(focus_now))"; fi

# NEW badges: adding a second show to the library looks for new episodes at once, and by then the
# first has one that aired after it was added. Marking the show watched takes its badge away.
add_show() {
  adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=series&id=$1'" "$PKG" >/dev/null
  sleep 4
  wait_focus '^info:play$' 15
  until_focus KEYCODE_DPAD_RIGHT '^info:library$' 5 && key KEYCODE_DPAD_CENTER 2 "add $1 to the library"
  key KEYCODE_BACK 1.5 "close $1"
}
new_badges() {  # $1 name for the dump: how many of the two fixture shows are marked New
  adbs uiautomator dump /sdcard/badges.xml >/dev/null
  adb_run pull /sdcard/badges.xml "$OUT/$1.xml" >/dev/null || true
  { grep -o 'content-desc="VYRK New Episode Fixture[^"]*, New"' "$OUT/$1.xml" || true; } | wc -l | tr -d ' '
}
add_show vyrk-new
sleep 8
add_show vyrk-new-2
for _ in $(seq 1 10); do [[ "$(focus_now)" =~ ^(tab|nav): ]] && break; key KEYCODE_DPAD_UP 1 "up to the tabs"; done
if until_focus KEYCODE_DPAD_RIGHT '^tab:library$' 8 && until_focus KEYCODE_DPAD_DOWN '^library#' 5; then
  # The latest added is first, so the first added is the second card.
  for _ in 1 2 3; do [[ "$(focus_now)" == 'library#1' ]] && break; key KEYCODE_DPAD_RIGHT 1 "to the show added first"; done
  shot new-episode-badge
  N=$(new_badges new-badge)
  if [[ "$N" == 1 ]]; then log "ok: only the show with an episode since it was added is marked New"
  else fail "expected one show marked New in the Library, found $N"; fi
  expect '^library#1$' "the show with a new episode"
  longpress KEYCODE_DPAD_CENTER 2
  if until_focus KEYCODE_DPAD_DOWN '^menu:watched$' 8; then
    key KEYCODE_DPAD_CENTER 2 "mark watched"
    N=$(new_badges new-badge-watched)
    if [[ "$N" == 0 ]]; then log "ok: the New badge goes once the show is watched"
    else fail "the New badge stayed after the show was marked watched"; fi
  fi
fi

# Arrange Home rows: move Continue Watching down past the first catalogue, see Home follow, then put
# the order back.
open_home_rows() {
  to_home_tab
  until_focus KEYCODE_DPAD_RIGHT '^nav:settings$' 8 || return 1
  key KEYCODE_DPAD_CENTER 2 "open settings"
  wait_focus '^settings:profile$' 6
  key KEYCODE_DPAD_RIGHT 1.2 "into Profile & appearance"
  until_focus KEYCODE_DPAD_DOWN '^set:home_rows$' 16 || return 1
  key KEYCODE_DPAD_CENTER 2 "Arrange"
  expect '^homerow:0$' "Arrange Home rows opens on the first row"
}
close_home_rows() {
  key KEYCODE_BACK 1.5 "close Arrange Home rows"
  expect '^set:home_rows$' "closing it returns to its setting"
  key KEYCODE_BACK 1.5 "leave settings"
  to_home_tab
}
if open_home_rows; then
  shot arrange-home-rows
  key KEYCODE_DPAD_CENTER 1 "pick up Continue Watching"
  key KEYCODE_DPAD_DOWN 1 "move it down"
  key KEYCODE_BACK 1.2 "cancel the move"
  expect '^homerow:0$' "Back puts the row back and stays on it"
  key KEYCODE_DPAD_CENTER 1 "pick it up again"
  for _ in 1 2 3 4 5 6; do key KEYCODE_DPAD_DOWN 0.8 "move it down"; done
  expect '^homerow:6$' "the row moves with the remote"
  shot arrange-home-rows-moving
  key KEYCODE_DPAD_CENTER 1 "put it down"
  close_home_rows
  for _ in 1 2 3; do [[ "$(focus_now)" == poster:* ]] && break; key KEYCODE_DPAD_DOWN 1.5 "to Home's first row"; done
  FIRST=$(focus_now)
  if [[ "$FIRST" == poster:* && "$FIRST" != poster:cw#* ]]; then log "ok: Home follows the new order (first row: $FIRST)"
  else fail "Continue Watching is still Home's first row (focus: $FIRST)"; fi
  shot home-rearranged
  until_focus KEYCODE_DPAD_DOWN '^poster:cw#' 8 && log "ok: Continue Watching is further down"
  if open_home_rows; then
    until_focus KEYCODE_DPAD_UP '^homerows:reset$' 3 && key KEYCODE_DPAD_CENTER 1.2 "reset the order"
    close_home_rows
    key KEYCODE_DPAD_DOWN 2 "back into Home"
    for _ in 1 2 3; do [[ "$(focus_now)" == poster:cw#* ]] && break; key KEYCODE_DPAD_DOWN 1.5 "to Continue Watching"; done
    key KEYCODE_DPAD_UP 1.5 "above Continue Watching"
    expect '^hero:watch$' "Reset order puts Continue Watching first again"
  fi
fi
to_home_tab

# Season progress: a show with two aired episodes and one tomorrow. Marking the first watched shows on
# its season at once, and its Library poster says one is left.
on_screen() {  # $1 name for the dump, $2 pattern
  adbs uiautomator dump /sdcard/screen.xml >/dev/null
  adb_run pull /sdcard/screen.xml "$OUT/$1.xml" >/dev/null || true
  grep -q "$2" "$OUT/$1.xml"
}
add_show vyrk-season
adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=series&id=vyrk-season'" "$PKG" >/dev/null
sleep 4
wait_focus '^info:play$' 15
key KEYCODE_DPAD_DOWN 1.4 "to the tabs"
key KEYCODE_DPAD_DOWN 1.4 "into the seasons"
expect '^season:1$' "the season's tab"
if on_screen season-start '0 of 2 watched' && grep -q '1 to come' "$OUT/season-start.xml"; then log "ok: the season says 0 of 2 watched, 1 to come"
else fail "the season doesn't say 0 of 2 watched, 1 to come"; fi
key KEYCODE_DPAD_DOWN 1.4 "to its first episode"
expect '^episode:vyrk-season:1:1$' "the first episode"
longpress KEYCODE_DPAD_CENTER 1.5
key KEYCODE_DPAD_DOWN 1.2 "to the episode's actions"
for _ in 1 2; do [[ "$(focus_now)" == episode:mark ]] && break; key KEYCODE_DPAD_LEFT 1 "to Mark watched"; done
expect '^episode:mark$' "Mark watched"
key KEYCODE_DPAD_CENTER 2 "mark episode 1 watched"
shot season-progress
if on_screen season-one-watched '1 of 2 watched'; then log "ok: the season says 1 of 2 watched"
else fail "the season doesn't say 1 of 2 watched"; fi
for _ in 1 2 3; do [[ "$(focus_now)" =~ ^(info|season|episode): ]] || break; key KEYCODE_BACK 1.5 "close the title page"; done
to_home_tab
if until_focus KEYCODE_DPAD_RIGHT '^tab:library$' 8; then
  sleep 4
  shot library-episodes-left
  if on_screen library-episodes-left 'content-desc="VYRK Season Fixture[^"]*, 1 left"'; then log "ok: its Library poster says 1 left"
  else fail "its Library poster doesn't say 1 left"; fi
  if grep -q '✓, New' "$OUT/library-episodes-left.xml"; then fail "a show is marked New and watched at once"
  else log "ok: no show is marked both New and watched"; fi

  # Library filters: the show just started is the only one in progress; its genre is offered; Clear
  # brings the others back.
  SEASON='content-desc="VYRK Season Fixture'; OTHER='content-desc="VYRK New Episode Fixture'
  only_season() { on_screen "$1" "$SEASON" && ! grep -q "$OTHER" "$OUT/$1.xml"; }
  key KEYCODE_DPAD_DOWN 1.2 "to the first filters"
  key KEYCODE_DPAD_DOWN 1.2 "to the second filters"
  for _ in $(seq 1 7); do [[ "$(focus_now)" == library:state:in_progress ]] && break; key KEYCODE_DPAD_LEFT 1 "to In progress"; done
  expect '^library:state:in_progress$' "the In progress filter"
  key KEYCODE_DPAD_CENTER 3 "only what is in progress"
  shot library-in-progress
  if only_season library-in-progress; then log "ok: In progress leaves only the started show"
  else fail "In progress doesn't leave only the started show"; fi
  if until_focus KEYCODE_DPAD_RIGHT '^library:genre$' 5; then
    key KEYCODE_DPAD_CENTER 2 "open the genres"
    expect '^library:option#0$' "the genre menu opens on All genres"
    key KEYCODE_DPAD_DOWN 1 "to the first genre"
    if on_screen library-genres 'A VYRK Genre (1)'; then log "ok: the genre menu counts the titles"
    else fail "the genre menu doesn't offer A VYRK Genre (1)"; fi
    shot library-genres
    key KEYCODE_DPAD_CENTER 2 "pick it"
    expect '^library:genre$' "focus returns to the Genre filter"
    if only_season library-genre && grep -q 'A VYRK Genre' "$OUT/library-genre.xml"; then log "ok: the genre filter shows its choice and its title"
    else fail "the genre filter lost its choice or its title"; fi
  fi
  if until_focus KEYCODE_DPAD_RIGHT '^library:clear$' 5; then
    key KEYCODE_DPAD_CENTER 2 "clear the filters"
    expect '^library:state:in_progress$' "Clear hands focus to the first filter"
    if on_screen library-cleared "$OTHER" && grep -q "$SEASON" "$OUT/library-cleared.xml"; then log "ok: Clear brings every title back"
    else fail "Clear didn't bring every title back"; fi
  fi

  # Mark watched on a show watched in part ticks its other aired episode, so it leaves In progress
  # for Finished; the remote moves to a neighbour, or to the filters when no title is left.
  if [[ "$(focus_now)" == library:state:in_progress ]]; then
    key KEYCODE_DPAD_CENTER 2 "only what is in progress"
    if until_focus KEYCODE_DPAD_DOWN '^library#0$' 3; then
      longpress KEYCODE_DPAD_CENTER 2
      if on_screen library-menu '"Mark watched"'; then log "ok: a show watched in part offers Mark watched"
      else fail "a show watched in part doesn't offer Mark watched"; fi
      until_focus KEYCODE_DPAD_DOWN '^menu:watched$' 8 && key KEYCODE_DPAD_CENTER 5 "mark the show watched"
      expect '^library(#|:)' "the remote stays in the Library once the show has left the filter"
      for _ in 1 2 3; do [[ "$(focus_now)" == library:* ]] && break; key KEYCODE_DPAD_UP 1 "up to the filters"; done
      for _ in $(seq 1 7); do [[ "$(focus_now)" == library:state:in_progress ]] && break; key KEYCODE_DPAD_LEFT 1 "to In progress"; done
      if until_focus KEYCODE_DPAD_RIGHT '^library:state:finished$' 3; then
        key KEYCODE_DPAD_CENTER 3 "only what is finished"
        shot library-finished
        if on_screen library-finished "$SEASON[^\"]*✓" && ! grep -q "$SEASON[^\"]* left" "$OUT/library-finished.xml"; then log "ok: Mark watched moves the show to Finished"
        else fail "the show marked watched isn't under Finished with a tick"; fi
      fi
    fi
  fi
fi
to_home_tab

# The clock in the top bar: the device's own time, give or take the minute the dump takes.
BEFORE=$(adbs date +%M)
if on_screen home-clock 'text="VYRK\|text="Home"\|content-desc="Home"'; then
  AFTER=$(adbs date +%M)
  if grep -Eq "text=\"[0-9]{1,2}:($BEFORE|$AFTER)[^0-9\"]*\"" "$OUT/home-clock.xml"; then log "ok: Home's top bar shows the time"
  else fail "Home's top bar doesn't show the time (:$BEFORE or :$AFTER)"; fi
else fail "Home's top bar couldn't be read"; fi
shot home-clock

# Cinema: a season is one row. Left and Right slide its episodes past a fixed frame that shows the one
# it holds with its synopsis; both ends hold and Up returns to the season. Home's rows share that frame.
set_theme() {  # $1 its place in the setting: 0 Classic, 1 Cinema
  to_home_tab
  until_focus KEYCODE_DPAD_RIGHT '^nav:settings$' 9 || return 1
  key KEYCODE_DPAD_CENTER 2 "open settings"
  focus_matches '^settings:profile$' 6 || return 1
  key KEYCODE_DPAD_RIGHT 1.2 "into Profile & appearance"
  until_focus KEYCODE_DPAD_DOWN '^set:theme:' 6 || return 1
  if [[ "$(focus_now)" != "set:theme:$1" ]]; then
    if (( $1 )); then key KEYCODE_DPAD_RIGHT 1.1 "to Cinema"; else key KEYCODE_DPAD_LEFT 1.1 "to Classic"; fi
  fi
  expect "^set:theme:$1\$" "the theme setting"
  key KEYCODE_DPAD_CENTER 1.5 "choose the theme"
  key KEYCODE_BACK 1.5 "leave settings"
}
open_title() {  # $1 series
  adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=series&id=$1'" "$PKG" >/dev/null
  sleep 5
  wait_focus '^info:play$' 15
}
to_episodes() { until_focus KEYCODE_DPAD_DOWN '^season:' 3 && key KEYCODE_DPAD_DOWN 1.4 "into the episodes"; }
close_title() { for _ in 1 2 3 4; do [[ "$(focus_now)" =~ ^(info|season|episode): ]] || break; key KEYCODE_BACK 1.5 "close the title page"; done; }
if set_theme 1; then
  open_title vyrk-season
  if to_episodes; then
    expect '^episode:vyrk-season:1:[123]$' "Cinema: Down from the season enters its episodes"
    for _ in 1 2 3; do key KEYCODE_DPAD_LEFT 1 "to the first episode"; done
    expect '^episode:vyrk-season:1:1$' "Cinema: the first episode holds the row's start"
    key KEYCODE_DPAD_RIGHT 1.4 "the next episode"
    expect '^episode:vyrk-season:1:2$' "Cinema: Right slides the next episode into the frame"
    if on_screen cinema-episode 'What happens in episode 2'; then log "ok: Cinema: the synopsis is the framed episode's"
    else fail "Cinema: the framed episode's synopsis isn't shown"; fi
    for _ in 1 2 3; do key KEYCODE_DPAD_RIGHT 1 "past the last episode"; done
    expect '^episode:vyrk-season:1:3$' "Cinema: the last episode holds the row's end"
    key KEYCODE_DPAD_LEFT 1.2 "back one episode"
    longpress KEYCODE_DPAD_CENTER 1.5
    expect '^episode:mark$' "Cinema: holding OK opens the watched actions"
    key KEYCODE_BACK 1.5 "close them"
    # A window of its own: the page behind it doesn't gain focus again, so ask where the remote is by moving it.
    key KEYCODE_DPAD_LEFT 1.2 "one episode back"
    expect '^episode:vyrk-season:1:1$' "Cinema: closing them returns to the episodes"
    key KEYCODE_DPAD_UP 1.2 "up to the season"
    expect '^season:1$' "Cinema: Up returns to the season"
  fi
  close_title
  # An add-on's own trailer file plays from the title page, without YouTube. The Library is open behind it.
  SHOWN_BEFORE=$(ev_count 'trailer shown file')
  open_title vyrk-season
  key KEYCODE_DPAD_RIGHT 1.2 "to Trailer"
  expect '^info:trailer$' "Cinema: the Trailer button"
  key KEYCODE_DPAD_CENTER 1 "play the trailer"
  for _ in $(seq 1 15); do (( $(ev_count 'trailer shown file') > SHOWN_BEFORE )) && break; sleep 1; done
  if (( $(ev_count 'trailer shown file') > SHOWN_BEFORE )); then
    log "ok: Cinema: an add-on's trailer file plays ($(adb_run logcat -d -s VyrkEvent:I 2>/dev/null | grep -oE 'trailer shown file ms=[0-9]+' | tail -n 1))"
  else fail "Cinema: the add-on's trailer file didn't play"; fi
  shot cinema-trailer-file
  key KEYCODE_BACK 1.5 "close the trailer"
  # Real artwork, for review. The emulator runs without animations: on for the first two, between
  # which the backdrop pans back over 16 seconds.
  adbs settings put global animator_duration_scale 1
  open_title tt0944947
  shot cinema-details; sleep 8; shot cinema-details-moved
  adbs settings put global animator_duration_scale 0
  if to_episodes; then
    sleep 3; shot cinema-episodes
    key KEYCODE_DPAD_RIGHT 3 "the next episode"; shot cinema-episodes-next
    key KEYCODE_DPAD_UP 1.5 "up to the season"; shot cinema-episodes-season
  fi
  close_title
  to_home_tab
  # Play is the banner's only button: Left and Right on it move through the featured titles.
  if until_focus KEYCODE_DPAD_DOWN '^hero:watch$' 2; then
    MOVED_BEFORE=$(ev_count 'hero moved')
    sleep 2; shot cinema-hero
    key KEYCODE_DPAD_RIGHT 2 "the next featured title"; shot cinema-hero-next
    expect '^hero:watch$' "Cinema: Right on the banner stays on Play"
    key KEYCODE_DPAD_LEFT 1.5 "the title before"
    expect '^hero:watch$' "Cinema: and so does Left"
    if (( $(ev_count 'hero moved') == MOVED_BEFORE + 2 )); then log "ok: Cinema: Left and Right move through the featured titles"
    else fail "Cinema: Left and Right on Play didn't change the featured title"; fi
  else fail "Cinema: Down from the tabs didn't reach the banner"; fi
  if until_focus KEYCODE_DPAD_DOWN '^poster:' 5; then
    sleep 2; shot cinema-home-row
    key KEYCODE_DPAD_RIGHT 1.5 "the next title"
    expect '^poster:.*#1$' "Cinema: Home's rows slide as before"
    key KEYCODE_DPAD_LEFT 1.5 "back to the first title"
    expect '^poster:.*#0$' "Cinema: and back"
  fi
  set_theme 0 || fail "couldn't return to the Classic theme"
else fail "couldn't choose the Cinema theme"; fi

# Ordinary info page, using AIO's real MAL/relation/canonical-parent response shape.
adbs am start -a android.intent.action.VIEW -d "'vyrk://open?type=series&id=mal:62516'" "$PKG" >/dev/null
sleep 11
wait_focus '^info:play$' 10
shot aio-season-logo
adbs uiautomator dump /sdcard/aio-season-logo.xml >/dev/null
adb_run pull /sdcard/aio-season-logo.xml "$OUT/aio-season-logo.xml" >/dev/null
if python - "$OUT/aio-season-logo.xml" <<'PY'
import sys, xml.etree.ElementTree as E
nodes = list(E.parse(sys.argv[1]).iter('node'))
title = 'DAN DA DAN Season 3'
assert any(n.get('class') == 'android.widget.ImageView' and n.get('content-desc') == title for n in nodes), 'AIO season logo was not rendered'
assert not any(n.get('text') == title for n in nodes), 'Text fallback hid the AIO logo'
PY
then log "ok: delayed AIO season metadata renders its inherited logo in the normal info page"
else fail "AIO season logo failed in normal info page"; fi
key KEYCODE_BACK 1 "close AIO fixture"

# Anime subtitles: a Kitsu-ID episode asks subtitle add-ons that know only IMDb IDs (here the test
# add-on, as OpenSubtitles) with its IMDb equivalent from the meta: IMDb season 2, episode 5.
if [[ -n "$ADDON_LOG" && -f "$ADDON_LOG" ]]; then
  open_fixture kitsu:90001
  asked=""
  for _ in $(seq 1 15); do
    asked=$(grep -oE 'GET /subtitles/[^ ]+' "$ADDON_LOG" | grep -E 'tt90001|kitsu%3A90001|kitsu:90001' | tail -n 3 | tr '\n' ' ' || true)
    [[ "$asked" == *"tt90001%3A2%3A5"* ]] && break
    sleep 1
  done
  if [[ "$asked" == *"/subtitles/series/tt90001%3A2%3A5.json"* ]]; then log "ok: an anime episode's subtitles are asked for by its IMDb season and episode"
  else fail "anime episode subtitles weren't asked for by IMDb ID (asked: ${asked:-nothing})"; fi
  shot anime-subtitles
  back_from_player
fi

# Subtitles inside the file take the size, colour, background and delay from VYRK. The screenshots
# are for review: each line names its second, and the test picture shows the time it belongs to.
if [[ -f ci/media/embedded-subs.mkv ]]; then
  subs_shot() {  # without the controls, which cover the subtitles
    dismiss_stall_prompt
    # They hide by themselves after 5 s. Back would hide them too, but leaves the player once they have.
    sleep 7
    [[ "$(window_now)" == *PlayerActivity* ]] || fail "$1: the player isn't in front"
    shot "$1"
  }
  open_fixture vyrk-embedded
  subs_shot embedded-subs-default
  back_from_player
  for _ in $(seq 1 10); do [[ "$(focus_now)" =~ ^(tab|nav): ]] && break; key KEYCODE_DPAD_UP 1 "up to the tabs"; done
  if until_focus KEYCODE_DPAD_RIGHT '^nav:settings$' 8; then
    key KEYCODE_DPAD_CENTER 2 "open settings"
    until_focus KEYCODE_DPAD_DOWN '^settings:subtitles$' 6
    key KEYCODE_DPAD_RIGHT 1.2 "into Subtitles"
    pick() {  # $1 setting, $2 option index: the row may be entered on either side of it
      until_focus KEYCODE_DPAD_DOWN "^set:$1:" 10 || return 0
      for _ in 1 2 3 4; do
        local at; at=$(focus_now); at=${at##*:}
        if (( at < $2 )); then key KEYCODE_DPAD_RIGHT 0.8; elif (( at > $2 )); then key KEYCODE_DPAD_LEFT 0.8; else break; fi
      done
      expect "^set:$1:$2$" "Subtitles › $1 option $2"
      key KEYCODE_DPAD_CENTER 1 "choose $1"
    }
    pick sub_size 3; pick sub_colour 1; pick sub_bg 1
    shot settings-subtitles-changed
    key KEYCODE_BACK 1.5 "leave settings"
    open_fixture vyrk-embedded
    subs_shot embedded-subs-styled
    key KEYCODE_CAPTIONS 3 "CC opens Audio & subtitles"
    if until_focus KEYCODE_DPAD_DOWN '^panel:delay_' 12; then
      # Down can land on any of the three: −0.5 s, +0.5 s, Reset.
      case "$(focus_now)" in
        panel:delay_minus) key KEYCODE_DPAD_RIGHT 1 "to +0.5 s" ;;
        panel:delay_reset) key KEYCODE_DPAD_LEFT 1 "to +0.5 s" ;;
      esac
      expect '^panel:delay_plus$' "the delay's +0.5 s button"
      for _ in $(seq 1 10); do key KEYCODE_DPAD_CENTER 0.3 "delay +0.5 s"; done
      key KEYCODE_BACK 1.5 "close the panel"
      subs_shot embedded-subs-delayed-5s
    fi
    back_from_player
  fi
else log "warn: no file with subtitles inside it (ffmpeg missing); embedded subtitles not checked"; fi

if ! python ci/anime_mode_probe.py --adb "$ADB" --package "$PKG" --out "$OUT/anime-mode"; then
  fail "anime mode normal-app journey failed"
fi

# ---------------------------------------------------------------- AniList on the Anime tab
# No add-on here opens Kitsu titles, so the Anime tab offers Anime Kitsu. Adding it (the live
# third-party add-on) brings AniList's rows: its four lists, then a row per genre. A title opens,
# and the genre rows load as they come on screen. AniList and Anime Kitsu are outside services:
# their being unreachable is reported, but an answer saying VYRK's request was wrong fails the build.
anilist_event() {  # the latest AniList result: "anilist ok main trending=28/30 …" or "anilist ok genres action=20/20 …"
  local o; o=$(adb_run logcat -d -s VyrkEvent:I 2>/dev/null || true)
  printf '%s\n' "$o" | grep -oE "anilist (ok|failed) $1( .*)?$" | grep -E "${2:-.}" | tail -n 1 || true
}
anilist_check() {  # $1 main|genres, $2 what, $3 a pattern the result must hold: 0 when the rows loaded
  local deadline=$((SECONDS + 45)) e=""
  while (( SECONDS < deadline )); do e=$(anilist_event "$1" "${3:-.}"); [[ -n "$e" ]] && break; sleep 1; done
  case "$e" in
    "anilist ok "*)
      # Each row reads shown/answered: AniList's titles, and how many of them an add-on opens.
      if [[ "$e" =~ =[1-9][0-9]*/ ]]; then log "ok: $2 ($e)"; return 0; fi
      fail "$2: AniList answered but no title could be opened ($e)" ;;
    *"code=400"*|*"code=200"*) fail "$2: AniList refused VYRK's request ($e)" ;;
    "") fail "$2: VYRK never asked AniList" ;;
    *) log "warn: $2: AniList unreachable or rate-limited, an outside service ($e)" ;;
  esac
  return 1
}
for _ in $(seq 1 6); do [[ "$(focus_now)" =~ ^(tab|nav): ]] && break; key KEYCODE_DPAD_UP 1 "up to the tabs"; done
if until_focus KEYCODE_DPAD_LEFT '^tab:home$' 8 && until_focus KEYCODE_DPAD_RIGHT '^tab:anime$' 6; then
  sleep 3; shot anilist-offer
  key KEYCODE_DPAD_DOWN 1.5 "into Anime"
  if focus_matches '^anilist:add_kitsu$' 10; then
    log "ok: the Anime tab offers Anime Kitsu for AniList's rows"
    key KEYCODE_DPAD_CENTER 2 "add Anime Kitsu"
    if focus_matches '^install:confirm$' 30; then
      # Not key(): the focused button goes with the card once the add-on is in, a moment before
      # focus is moved on, and key() would count that moment as focus lost.
      adb_run shell input keyevent KEYCODE_DPAD_CENTER; echo "KEYCODE_DPAD_CENTER | install Anime Kitsu" >> "$TRACE"
      if anilist_check main "AniList's four lists"; then
        if focus_matches '^poster:anilist:trending#0$' 20; then log "ok: with Anime Kitsu added, focus moved from the card to AniList's first row"
        else fail "after adding Anime Kitsu, focus is '$(focus_now)' instead of AniList's first row"; fi
        sleep 2; shot anilist-rows
        key KEYCODE_DPAD_CENTER 2 "open an AniList title"
        if focus_matches '^info:' 40; then log "ok: an AniList title opens through Anime Kitsu ($(focus_now))"; sleep 3; shot anilist-title
        else fail "an AniList title didn't open: focus is '$(focus_now)'"; fi
        key KEYCODE_BACK 2 "back to the rows"
        wait_focus '^poster:anilist:trending#' 15 || true
        # The first genre rows are asked for right after the lists, so they're ready on the way down.
        if anilist_check genres "AniList's first genre rows" 'action='; then
          if until_focus KEYCODE_DPAD_DOWN '^poster:anilist:genre:action#' 6; then
            log "ok: the Action row follows AniList's lists"; sleep 2; shot anilist-genre-rows
            until_focus KEYCODE_DPAD_DOWN '^poster:anilist:genre:fantasy#' 6 || true
            # Fantasy is the fifth genre: on screen now, so its batch is asked for.
            anilist_check genres "AniList's next genre rows, as they came on screen" 'fantasy=' && shot anilist-genre-more
            # Expanding cards (Settings › Profile & appearance): the focused AniList poster widens into a
            # landscape picture with its logo, never the portrait poster cropped (screenshots for review).
            for _ in $(seq 1 10); do [[ "$(focus_now)" =~ ^(tab|nav): ]] && break; key KEYCODE_DPAD_UP 1 "up to the tabs"; done
            if until_focus KEYCODE_DPAD_RIGHT '^nav:settings$' 8; then
              key KEYCODE_DPAD_CENTER 2 "open settings"
              if focus_matches '^settings:profile$' 6; then
                key KEYCODE_DPAD_RIGHT 1.2 "into Profile & appearance"
                if until_focus KEYCODE_DPAD_DOWN '^set:expand_cards:' 20; then
                  key KEYCODE_DPAD_CENTER 1.2 "Expanding cards: on"
                  key KEYCODE_DPAD_LEFT 1.2 "back to the groups"
                  for _ in $(seq 1 4); do [[ "$(focus_now)" =~ ^(tab|nav): ]] && break; key KEYCODE_DPAD_UP 1 "up to the tabs"; done
                  if until_focus KEYCODE_DPAD_LEFT '^tab:anime$' 8; then
                    # Anime Kitsu's catalogues give the tab a featured title now: step down past it.
                    if until_focus KEYCODE_DPAD_DOWN '^poster:anilist:' 4; then
                      sleep 3; shot anilist-expanded
                      key KEYCODE_DPAD_RIGHT 2 "the next card widens"
                      sleep 3; shot anilist-expanded-next
                      log "ok: expanding cards on AniList's rows ($(focus_now))"
                    else log "warn: expanding cards: focus is '$(focus_now)', not an AniList poster"; fi
                  fi
                fi
              fi
            fi
          fi
        fi
      fi
    else
      log "warn: Anime Kitsu's manifest didn't load (an outside service); focus is '$(focus_now)'"
      key KEYCODE_BACK 1.5 "close the install prompt"
    fi
  else
    fail "the Anime tab didn't offer Anime Kitsu: focus is '$(focus_now)'"
  fi
fi
fi # end of part 2

# ---------------------------------------------------------------- results
adb_run logcat -d > "$OUT/logcat.txt" || true
PKGS=$(adbs cmd package list packages -U "$PKG" || true)
APP_UID=$(printf '%s\n' "$PKGS" | grep -oE 'uid:[0-9]+' | head -n 1 | cut -d: -f2 || true)
adb_run logcat -d --uid="$APP_UID" > "$OUT/logcat-app.txt" 2>/dev/null || grep -i vyrk "$OUT/logcat.txt" > "$OUT/logcat-app.txt" || true
if grep -qiE 'authKey|password=|token=|10\.0\.2\.2:7000/[^ ]*manifest' "$OUT/logcat-app.txt"; then fail "secret-like text or an unredacted add-on URL in VYRK's logcat"; fi
if grep -q 'FATAL EXCEPTION' "$OUT/logcat.txt"; then fail "app crashed (see logcat.txt)"; fi
log "trace: $(wc -l < "$TRACE") keys"
if (( FAILURES > 0 )); then log "$FAILURES check(s) failed"; exit 1; fi
log "journey passed"

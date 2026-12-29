#!/usr/bin/env bash
# Draws widgets on the connected device with the debug build and puts them on one sheet.
#
#   tools/draw.sh <name> <light|dark> <widgets> [columns]
#
# <widgets> are ids or categories, separated by commas: tools/draw.sh notes light notes_widget,people
# IDLE=1 stops the music. With TILE=4x2 in front they fill a tile of that many cells. The pictures go to build/drawings/<name>/, the sheet next to them. Needs adb and ImageMagick.
set -euo pipefail
cd "$(dirname "$0")/.."
app=dev.md3.widgets.debug
out=build/drawings/$1
dark=false; back='#dfe6ee'
[ "$2" = dark ] && dark=true && back='#101418'
rm -rf "$out"; mkdir -p "$out"
since=$(adb shell "date '+%m-%d %H:%M:%S.000'" | tr -d '\r')
report() { adb shell "logcat -d -T '$since' -s Export AndroidRuntime:E" | tr -d '\r' | grep -v '^---' | cut -c34-; }
adb shell am broadcast -n $app/dev.md3.widgets.ExportReceiver --es only "$3" --ei size "${SIZE:-360}" ${TILE:+--es tile $TILE} ${IDLE:+--ez idle true} --ez dark $dark >/dev/null
for _ in $(seq 50); do report | grep -q ': done' && break; sleep 1; done
report | grep -iE 'fail|exception|error| at ' || true
adb exec-out run-as $app tar -C files -cf - export | tar -xf - -C "$out" --strip-components=1
adb shell run-as $app rm -rf files/export
font=app/src/main/res/font/google_sans_flex.ttf
montage -font "$font" -pointsize 14 -background "$back" -fill '#888' -label '%t' "$out"/*.png -tile "${4:-5}x" -geometry "${THUMB:-360x360}>+12+8" "$out.png"
echo "$(ls "$out" | wc -l) widgets: $out.png"

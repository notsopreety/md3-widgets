#!/usr/bin/env bash
# Draws the pictures the launcher shows in its widget list. Run it after adding a widget or
# changing how one looks, with the debug build on a connected device, then tools/widgets.py.
#
#   tools/previews.sh <widgets or categories, separated by commas>
set -euo pipefail
cd "$(dirname "$0")/.."
SIZE=300 tools/draw.sh previews light "$1"
for file in build/drawings/previews/*.png; do
    magick "$file" -quality 88 "app/src/main/res/drawable-nodpi/preview_$(basename "$file" .png).webp"
done
tools/widgets.py

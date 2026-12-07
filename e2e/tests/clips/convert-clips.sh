#!/usr/bin/env bash
# Converts journey recordings (*.webm) into H.264 MP4 and optimized GIF previews.
# Usage: convert-clips.sh <in-dir> <out-dir>. Exits non-zero when an output breaks its size budget.
set -euo pipefail

readonly MP4_MAX_BYTES=$((8 * 1024 * 1024))
readonly GIF_MAX_BYTES=$((5 * 1024 * 1024))
# GIF ladder: first rung is the target (20 fps, 640 px); later rungs shrink only if the first exceeds the budget.
# The drifting aurora adds colour noise that defeats palette compression, so the lower rungs go further down.
readonly GIF_LADDER=("20 640" "12 480" "10 360" "8 320" "6 240")

in_dir=$1
out_dir=$2
mkdir -p "$out_dir"

check_size() {
  local file=$1 max=$2 size
  size=$(stat -c%s "$file")
  if [ "$size" -gt "$max" ]; then
    echo "::error::$(basename "$file") is $size bytes, over the $max budget"
    exit 1
  fi
}

# Recordings start before the first paint, so the leading black run is trimmed.
# Input seek is frame-accurate when re-encoding.
# shortcut: a black run longer than MAX_TRIM seconds is kept, so a slow first paint cannot eat real content.
readonly MAX_TRIM=3
lead_trim() {
  local black_end
  black_end=$(ffmpeg -hide_banner -i "$1" -vf "blackdetect=d=0.05:pix_th=0.10" -an -f null - 2>&1 \
    | sed -n 's/.*black_start:0 black_end:\([0-9.]*\).*/\1/p' | head -1)
  if [ -n "$black_end" ] && awk -v t="$black_end" -v m="$MAX_TRIM" 'BEGIN { exit !(t <= m) }'; then
    echo "$black_end"
  else
    echo 0
  fi
}

make_gif() {
  local src=$1 dst=$2 fps=$3 width=$4 start=$5 palette
  palette=$(mktemp --suffix=.png)
  local filter="fps=$fps,scale='min($width,iw)':-2:flags=lanczos"
  ffmpeg -y -loglevel error -ss "$start" -i "$src" -vf "$filter,palettegen=stats_mode=diff" "$palette"
  ffmpeg -y -loglevel error -ss "$start" -i "$src" -i "$palette" \
    -lavfi "$filter [x]; [x][1:v] paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle" \
    -loop 0 "$dst"
  rm -f "$palette"
}

shopt -s nullglob
recordings=("$in_dir"/*.webm)
if [ ${#recordings[@]} -eq 0 ]; then
  echo "::error::no .webm recordings in $in_dir"
  exit 1
fi

for src in "${recordings[@]}"; do
  name=$(basename "$src" .webm)
  mp4="$out_dir/$name.mp4"
  gif="$out_dir/$name.gif"

  start=$(lead_trim "$src")
  ffmpeg -y -loglevel error -ss "$start" -i "$src" -an -c:v libx264 -preset slow -crf 23 -pix_fmt yuv420p -movflags +faststart "$mp4"
  check_size "$mp4" "$MP4_MAX_BYTES"

  for rung in "${GIF_LADDER[@]}"; do
    read -r fps width <<<"$rung"
    make_gif "$src" "$gif" "$fps" "$width" "$start"
    if [ "$(stat -c%s "$gif")" -le "$GIF_MAX_BYTES" ]; then break; fi
  done
  check_size "$gif" "$GIF_MAX_BYTES"
  echo "$name: mp4 $(stat -c%s "$mp4") B, gif $(stat -c%s "$gif") B"
done

#!/usr/bin/env bash
set -euo pipefail
mkdir -p app/src/main/res/raw
ffmpeg -hide_banner -loglevel error -y -f lavfi -i 'sine=frequency=440:duration=10' -af volume=0.3 -c:a aac -b:a 64k app/src/main/res/raw/test_audio.m4a
ffmpeg -hide_banner -loglevel error -y -f lavfi -i 'testsrc2=size=640x360:rate=24:duration=8' -c:v libx264 -pix_fmt yuv420p -profile:v baseline -movflags +faststart app/src/main/res/raw/test_video.mp4

#!/bin/sh
# MSIX prototipi uchun logolar: res/on.ico ning 256×256 kadridan (indeks 7) 3 ta PNG.
# Faqat Docker'da (W-003), ImageMagick 6 (`convert`) — dev asbob, ilovaga kirmaydi. windows/ ildizidan:
#   MSYS_NO_PATHCONV=1 docker run --rm -v "E:/Yangi-Alifbo/windows:/w" -w /w ubuntu:24.04 bash -c '
#     apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq imagemagick >/dev/null &&
#     sh packaging/msix/make-assets.sh'
set -e
cd "$(dirname "$0")/../.."
src='res/on.ico[7]'
out=packaging/msix/Assets
mkdir -p "$out"
convert "$src" -resize 50x50 PNG32:"$out/StoreLogo.png"
convert "$src" -resize 44x44 PNG32:"$out/Square44x44Logo.png"
convert "$src" -resize 150x150 PNG32:"$out/Square150x150Logo.png"
# Dalil: manba kadri va natija o'lchamlari
identify "$src"
identify "$out"/*.png

#!/bin/sh
# Diagnostika (2-bosqich, W-018): faqat build/ ga — dist/ va installer'ga kirmaydi; ../../build.sh ga bog'liq emas.
# Docker'da windows/ ildizidan: sh tools/diag/build.sh
set -e
cd "$(dirname "$0")/../.."
mkdir -p build
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -municode -static -o build/seldiag.exe \
    tools/diag/seldiag.c src/seltext.c src/engine.c -lole32 -loleaut32 -luuid
echo "build/seldiag.exe: $(wc -c < build/seldiag.exe) B"

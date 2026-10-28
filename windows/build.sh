#!/bin/sh
# Linuxda Windows uchun yig'ish (mingw-w64 + NSIS). Windows'da: MSYS2/MinGW bilan xuddi shu buyruqlar.
set -e
cd "$(dirname "$0")"
mkdir -p dist build
gcc -Wall -Wextra -O2 -o build/test_engine tests/test_engine.c src/engine.c && ./build/test_engine
gcc -Wall -Wextra -O2 -o build/test_consent tests/test_consent.c src/consent.c && ./build/test_consent
gcc -Wall -Wextra -O2 -o build/test_consent_edge tests/test_consent_edge.c src/consent.c && ./build/test_consent_edge
x86_64-w64-mingw32-windres -c 65001 -I res res/app.rc -O coff -o build/app.res
x86_64-w64-mingw32-gcc -O2 -s -Wall -Wextra -municode -mwindows -static \
    -o dist/YangiAlifbo.exe src/main.c src/engine.c src/consent.c build/app.res \
    -lole32 -loleaut32 -luuid
makensis -V2 -INPUTCHARSET UTF8 installer/setup.nsi
ls -la dist

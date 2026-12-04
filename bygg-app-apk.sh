#!/bin/bash
echo "=== Startar testbygge (APK) för Nifels Nystan ==="

npx cap sync android

cd android
./gradlew assembleDebug

if [ $? -eq 0 ]; then
    cp app/build/outputs/apk/debug/app-debug.apk ~/Hämtningar/NifelsNystan-TEST.apk
    echo "KLART! Filen ligger nu direkt i Hämtningar som NifelsNystan-TEST.apk"
    xdg-open ~/Hämtningar/
else
    echo "Något gick fel vid testbygget."
fi

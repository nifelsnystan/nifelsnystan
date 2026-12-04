#!/bin/bash
export JAVA_HOME=/var/lib/flatpak/app/com.google.AndroidStudio/x86_64/stable/3f1346e6184452576ac7152018d3602067a1c06fe32bfc2a02782504b1b51be7/files/extra/jbr
export PATH=$JAVA_HOME/bin:$PATH
echo "=== Startar automatiskt app-bygge för Nifels Nystan ==="

npx cap sync android

GRADLE_FIL="android/app/build.gradle"
NUVARANDE_KOD=$(grep "versionCode" $GRADLE_FIL | awk '{print $2}')
NUVARANDE_NAMN=$(grep "versionName" $GRADLE_FIL | awk -F'"' '{print $2}')
NY_KOD=$((NUVARANDE_KOD + 1))

# Dela upp nuvarande versionName i MAJOR, MINOR och PATCH (fyller i 0 om PATCH saknas)
IFS='.' read -r MAJOR MINOR PATCH <<< "$NUVARANDE_NAMN"
MAJOR=${MAJOR:-1}
MINOR=${MINOR:-0}
PATCH=${PATCH:-0}

V_PATCH="$MAJOR.$MINOR.$((PATCH + 1))"
V_MINOR="$MAJOR.$((MINOR + 1)).0"
V_MAJOR="$((MAJOR + 1)).0.0"

echo ""
echo "Nuvarande version: $NUVARANDE_NAMN (versionCode: $NUVARANDE_KOD)"
echo "Vilken typ av uppdatering gör du?"
echo "  1) PATCH - Buggfixar             -> $V_PATCH"
echo "  2) MINOR - Mindre nyheter        -> $V_MINOR"
echo "  3) MAJOR - Stora uppdateringar   -> $V_MAJOR"
read -p "Välj [1-3]: " VAL

case $VAL in
  1) NYTT_NAMN="$V_PATCH" ;;
  2) NYTT_NAMN="$V_MINOR" ;;
  3) NYTT_NAMN="$V_MAJOR" ;;
  *) echo "Ogiltigt val. Avbryter bygget."; exit 1 ;;
esac

sed -i "s/versionCode $NUVARANDE_KOD/versionCode $NY_KOD/g" $GRADLE_FIL
sed -i "s/versionName \".*\"/versionName \"$NYTT_NAMN\"/g" $GRADLE_FIL
echo ""
echo "Uppdaterade till version $NYTT_NAMN (versionCode $NY_KOD)"
echo ""

cd android
./gradlew bundleRelease \
-Pandroid.injected.signing.store.file=/home/betty/Hämtningar/min-nyckel.jks \
-Pandroid.injected.signing.store.password=Shadow88! \
-Pandroid.injected.signing.key.alias=key0 \
-Pandroid.injected.signing.key.password=Shadow88!

if [ $? -eq 0 ]; then
  echo "KLART! Öppnar mappen med app-release.aab..."
  xdg-open app/build/outputs/bundle/release/
else
  echo "Något gick fel vid bygget. Kontrollera lösenordet eller sökvägen till nyckelfilen."
fi


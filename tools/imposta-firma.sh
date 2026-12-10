#!/usr/bin/env bash
# Crea una volta la chiave di firma di Tab Reader e la mette nei secret del repository,
# così ogni release si installa sopra la precedente senza disinstallare.
# La chiave resta in ~/.android-keystores (fuori dal repository): va conservata con un
# backup, perché senza di lei gli aggiornamenti non si installano più sopra l'app.
# Richiede: keytool (JDK 17), gh autenticato sul repository.
set -euo pipefail

DIR="$HOME/.android-keystores"
KS="$DIR/tabreader-release.jks"
PROPS="$DIR/tabreader-keystore.properties"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

mkdir -p "$DIR"
chmod 700 "$DIR"
if [ ! -f "$KS" ]; then
  PW="$(openssl rand -hex 24)"
  keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias tabreader -keyalg RSA -keysize 4096 \
    -validity 10000 -storepass "$PW" -keypass "$PW" -dname "CN=Tab Reader, O=Darkglassd3v" > /dev/null
  printf 'storeFile=%s\nstorePassword=%s\nkeyAlias=tabreader\nkeyPassword=%s\n' "$KS" "$PW" "$PW" > "$PROPS"
  chmod 600 "$KS" "$PROPS"
  echo "Chiave creata: $KS"
else
  echo "Chiave già presente: $KS"
fi

PW="$(grep '^storePassword=' "$PROPS" | cut -d= -f2-)"
cd "$ROOT"
cp "$PROPS" keystore.properties   # per le build firmate in locale; è in .gitignore
base64 < "$KS" | tr -d '\n' | gh secret set TABREADER_KEYSTORE_BASE64
printf '%s' "$PW" | gh secret set TABREADER_STORE_PASSWORD
printf '%s' "$PW" | gh secret set TABREADER_KEY_PASSWORD
printf 'tabreader' | gh secret set TABREADER_KEY_ALIAS
echo "Secret impostati. Le prossime release saranno firmate con questa chiave."

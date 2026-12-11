#!/usr/bin/env bash
# compare_apks.sh — prüft, ob zwei APKs inhaltlich identisch (reproduzierbar) sind.
# Linux/WSL-Pendant zu scripts/compare_apks.ps1 (gleiche Semantik).
# Vergleich pro ZIP-Eintrag (Name + SHA-256 des Inhalts). Der APK-Signing-Block
# ist kein ZIP-Eintrag und wird damit bewusst nicht verglichen.
#
# Nutzung:
#   scripts/compare_apks.sh <apkA> <apkB>
#   # z. B. lokal gebaut vs. Release-Asset von GitHub:
#   gh release download v1.7 --dir /tmp/ci --repo susertux/fernweh
#   scripts/compare_apks.sh app/build/outputs/apk/release/app-release.apk /tmp/ci/app-release.apk
#
# Exit-Code 0 = Inhalte identisch (reproduzierbar), 1 = Unterschiede, 2 = Aufruf-/Dateifehler.
# Voraussetzungen: unzip, sha256sum

set -u

if [ "$#" -ne 2 ]; then
    echo "Nutzung: $0 <apkA> <apkB>" >&2
    exit 2
fi

apkA=$1
apkB=$2

for f in "$apkA" "$apkB"; do
    if [ ! -f "$f" ]; then
        echo "Datei nicht gefunden: $f" >&2
        exit 2
    fi
done

# Pro ZIP-Eintrag eine Zeile "<SHA256>  <Eintragsname>", sortiert.
hashes() {
    unzip -Z1 "$1" | LC_ALL=C sort | while IFS= read -r entry; do
        h=$(unzip -p "$1" "$entry" | sha256sum | cut -d' ' -f1)
        printf '%s  %s\n' "$h" "$entry"
    done
}

tmpA=$(mktemp)
tmpB=$(mktemp)
trap 'rm -f "$tmpA" "$tmpB"' EXIT

hashes "$apkA" > "$tmpA"
hashes "$apkB" > "$tmpB"

countA=$(wc -l < "$tmpA")
countB=$(wc -l < "$tmpB")

echo "A: $apkA ($countA Eintraege)"
echo "B: $apkB ($countB Eintraege)"

diff_out=$(diff "$tmpA" "$tmpB")
if [ -z "$diff_out" ]; then
    echo "ERGEBNIS: inhalte bit-identical -> REPRODUZIERBAR"
    exit 0
else
    n=$(printf '%s\n' "$diff_out" | grep -c '^[<>]')
    echo "ERGEBNIS: $n Unterschiede (diff: '<' = nur/geaendert in A, '>' = nur/geaendert in B):"
    printf '%s\n' "$diff_out" | head -50
    exit 1
fi

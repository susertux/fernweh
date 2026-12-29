#!/usr/bin/env bash
# Installiert die fuer CI gepinnten Linux-x86_64-Scanner nach SHA-256-Pruefung.
set -euo pipefail

GITLEAKS_VERSION=8.16.0
GITLEAKS_ARCHIVE=gitleaks_8.16.0_linux_x64.tar.gz
GITLEAKS_SHA256=f8d4fabedaeaabd2a3e7e7b96394b8ddeff0be32941a1719aedee08fc8678601
TRUFFLEHOG_VERSION=3.101.0
TRUFFLEHOG_ARCHIVE=trufflehog_3.101.0_linux_amd64.tar.gz
TRUFFLEHOG_SHA256=6e23e5a51c4be627243c31300c3b00f0aa8582d8de691c6be1d0a0b4e4108b67

for command_name in curl tar sha256sum; do
    if ! command -v "$command_name" >/dev/null 2>&1; then
        printf 'Fehlt: %s\n' "$command_name" >&2
        exit 2
    fi
done

if [[ "$(uname -s)" != Linux || "$(uname -m)" != x86_64 ]]; then
    echo "Die gepinnten Pakete unterstützen nur Linux x86_64." >&2
    exit 2
fi

INSTALL_ROOT="${1:-${RUNNER_TEMP:-/tmp}/fernweh-secret-scanners}"
install -d -m 0755 "$INSTALL_ROOT"
INSTALL_ROOT=$(cd "$INSTALL_ROOT" && pwd -P)
BIN_DIR="$INSTALL_ROOT/bin"
install -d -m 0755 "$BIN_DIR"

DOWNLOAD_DIR=$(mktemp -d "${TMPDIR:-/tmp}/fernweh-scanner-packages.XXXXXXXX")
trap 'rm -rf -- "$DOWNLOAD_DIR"' EXIT
chmod 0700 "$DOWNLOAD_DIR"

install_scanner() {
    local url=$1
    local archive_name=$2
    local expected_sha256=$3
    local binary=$4
    local archive="$DOWNLOAD_DIR/$archive_name"

    curl --fail --silent --show-error --location --proto '=https' --tlsv1.2 \
        --retry 3 --retry-delay 2 --max-time 180 \
        --output "$archive" "$url"
    if ! printf '%s  %s\n' "$expected_sha256" "$archive" | sha256sum --check --status; then
        printf 'SHA-256-Pruefung fehlgeschlagen: %s\n' "$archive_name" >&2
        return 1
    fi
    tar -xzf "$archive" -C "$BIN_DIR" "$binary"
    chmod 0755 "$BIN_DIR/$binary"
}

install_scanner \
    "https://github.com/gitleaks/gitleaks/releases/download/v${GITLEAKS_VERSION}/${GITLEAKS_ARCHIVE}" \
    "$GITLEAKS_ARCHIVE" "$GITLEAKS_SHA256" gitleaks
install_scanner \
    "https://github.com/trufflesecurity/trufflehog/releases/download/v${TRUFFLEHOG_VERSION}/${TRUFFLEHOG_ARCHIVE}" \
    "$TRUFFLEHOG_ARCHIVE" "$TRUFFLEHOG_SHA256" trufflehog

GITLEAKS_VERSION_OUTPUT=$("$BIN_DIR/gitleaks" version)
TRUFFLEHOG_VERSION_OUTPUT=$("$BIN_DIR/trufflehog" --version)
if [[ "$GITLEAKS_VERSION_OUTPUT" != "$GITLEAKS_VERSION" ]]; then
    printf 'Unerwartete gitleaks-Version: %s\n' "$GITLEAKS_VERSION_OUTPUT" >&2
    exit 1
fi
if [[ "$TRUFFLEHOG_VERSION_OUTPUT" != "trufflehog $TRUFFLEHOG_VERSION" ]]; then
    printf 'Unerwartete Trufflehog-Version: %s\n' "$TRUFFLEHOG_VERSION_OUTPUT" >&2
    exit 1
fi

if [[ -n "${GITHUB_PATH:-}" ]]; then
    printf '%s\n' "$BIN_DIR" >> "$GITHUB_PATH"
fi
printf 'GITLEAKS_VERSION=%s\n' "$GITLEAKS_VERSION_OUTPUT"
printf 'TRUFFLEHOG_VERSION=%s\n' "$TRUFFLEHOG_VERSION_OUTPUT"
printf 'SCANNER_BIN_DIR=%s\n' "$BIN_DIR"

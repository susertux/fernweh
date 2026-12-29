#!/usr/bin/env bash
# Prueft Working Tree und exakte HEAD-History mit gitleaks und Trufflehog.
# Reports bleiben privat; ausgegeben werden nur Exit-Codes und Trefferzahlen.
set -euo pipefail
umask 077

SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
REPO_ROOT=$(git -C "$SCRIPT_DIR" rev-parse --show-toplevel)
cd "$REPO_ROOT"
export GIT_TERMINAL_PROMPT=0

for command_name in git gitleaks trufflehog python3 cp; do
    if ! command -v "$command_name" >/dev/null 2>&1; then
        printf 'Fehlt: %s\n' "$command_name" >&2
        exit 2
    fi
done

CONFIG="$REPO_ROOT/.gitleaks.toml"
if [[ ! -f "$CONFIG" ]]; then
    printf 'Konfiguration fehlt: %s\n' "$CONFIG" >&2
    exit 2
fi

CANDIDATE=$(git rev-parse --verify 'HEAD^{commit}')
GIT_DIR=$(git rev-parse --absolute-git-dir)
if [[ -n "${SCAN_REPORT_DIR:-}" ]]; then
    if [[ "$SCAN_REPORT_DIR" != /* ]]; then
        echo "SCAN_REPORT_DIR muss ein absoluter Pfad sein." >&2
        exit 2
    fi
    REPORT_DIR=$SCAN_REPORT_DIR
else
    REPORT_ROOT="$GIT_DIR/secret-scan-reports"
    install -d -m 0700 "$REPORT_ROOT"
    REPORT_DIR="$REPORT_ROOT/$(date -u +%Y%m%dT%H%M%SZ)-$$"
fi
install -d -m 0700 "$REPORT_DIR"
chmod 0700 "$REPORT_DIR"
printf 'SCAN_HEAD=%s\n' "$CANDIDATE"
printf 'SCAN_REPORT_DIR=%s\n' "$REPORT_DIR"

SNAPSHOT_DIR=$(mktemp -d "${TMPDIR:-/tmp}/fernweh-tree.XXXXXXXX")
HISTORY_DIR=
cleanup() {
    rm -rf -- "$SNAPSHOT_DIR"
    if [[ -n "$HISTORY_DIR" ]]; then
        rm -rf -- "$HISTORY_DIR"
    fi
}
trap cleanup EXIT
chmod 0700 "$SNAPSHOT_DIR"
HISTORY_DIR=$(mktemp -d "${TMPDIR:-/tmp}/fernweh-history.XXXXXXXX")
chmod 0700 "$HISTORY_DIR"

# Versionierte sowie neue, nicht ignorierte Dateien; ignored Signing-Dateien
# und Build-Artefakte werden nicht in den Snapshot kopiert.
TREE_FILES=0
while IFS= read -r -d '' path; do
    if [[ -e "$path" || -L "$path" ]]; then
        cp --parents -a -- "$path" "$SNAPSHOT_DIR/"
        TREE_FILES=$((TREE_FILES + 1))
    fi
done < <(git ls-files -z --cached --others --exclude-standard)
printf 'TREE_FILES=%d\n' "$TREE_FILES"

# Ein temporaeres Repository mit genau dem Kandidaten verhindert, dass andere
# Branches oder Tags in den History-Scan gelangen.
git init --quiet "$HISTORY_DIR"
git -C "$HISTORY_DIR" fetch --quiet "$REPO_ROOT" "$CANDIDATE"
git -c core.hooksPath=/dev/null -C "$HISTORY_DIR" checkout --quiet --detach FETCH_HEAD
if [[ "$(git -C "$HISTORY_DIR" rev-parse HEAD)" != "$CANDIDATE" ]]; then
    echo "History-Kandidat konnte nicht exakt reproduziert werden." >&2
    exit 2
fi

OVERALL_STATUS=0

run_gitleaks() {
    local label=$1
    local source=$2
    shift 2
    local report="$REPORT_DIR/gitleaks-$label.json"
    local log="$REPORT_DIR/gitleaks-$label.log"
    local status=0
    local count=0
    printf '[]\n' > "$report"
    : > "$log"
    chmod 0600 "$report" "$log"

    gitleaks detect --source "$source" --config "$CONFIG" --no-banner --redact \
        --report-format json --report-path "$report" "$@" >"$log" 2>&1 || status=$?
    chmod 0600 "$report" "$log"

    if ! count=$(python3 - "$report" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as handle:
    findings = json.load(handle)
if not isinstance(findings, list):
    raise ValueError("unexpected gitleaks report")
print(len(findings))
PY
    ); then
        printf 'GITLEAKS_%s_REPORT_ERROR=true\n' "$label" >&2
        OVERALL_STATUS=1
        count=0
    fi
    printf 'GITLEAKS_%s_EXIT=%d GITLEAKS_%s_FINDINGS=%d\n' \
        "$label" "$status" "$label" "$count"
    if (( status != 0 || count != 0 )); then
        OVERALL_STATUS=1
    fi
}

run_trufflehog() {
    local label=$1
    local mode=$2
    local source=$3
    local report="$REPORT_DIR/trufflehog-$label.jsonl"
    local log="$REPORT_DIR/trufflehog-$label.log"
    local status=0
    local count=0
    : > "$report"
    : > "$log"
    chmod 0600 "$report" "$log"

    if [[ "$mode" == tree ]]; then
        trufflehog filesystem --no-verification --no-update --fail-on-scan-errors \
            --fail --json --max-symlink-depth=0 "$source" >"$report" 2>"$log" || status=$?
    else
        trufflehog git --no-verification --no-update --fail-on-scan-errors \
            --fail --json "file://$source" >"$report" 2>"$log" || status=$?
    fi
    chmod 0600 "$report" "$log"

    if ! count=$(python3 - "$report" <<'PY'
import json
import sys

count = 0
with open(sys.argv[1], encoding="utf-8") as handle:
    for line in handle:
        if line.strip():
            json.loads(line)
            count += 1
print(count)
PY
    ); then
        printf 'TRUFFLEHOG_%s_REPORT_ERROR=true\n' "$label" >&2
        OVERALL_STATUS=1
        count=0
    fi
    printf 'TRUFFLEHOG_%s_EXIT=%d TRUFFLEHOG_%s_FINDINGS=%d\n' \
        "$label" "$status" "$label" "$count"
    if (( status != 0 || count != 0 )); then
        OVERALL_STATUS=1
    fi
}

run_gitleaks TREE "$SNAPSHOT_DIR" --no-git
run_gitleaks HISTORY "$HISTORY_DIR" --log-opts=HEAD
run_trufflehog TREE tree "$SNAPSHOT_DIR"
run_trufflehog HISTORY history "$HISTORY_DIR"

if (( OVERALL_STATUS != 0 )); then
    echo "SECRET_SCAN_OK=false" >&2
    exit 1
fi
echo "SECRET_SCAN_OK=true"

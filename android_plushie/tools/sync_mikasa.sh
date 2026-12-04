#!/usr/bin/env bash
# Copy the app's runbook, procedures, templates and asset prompts into Mikasa's scrolls and commit them there.
# Usage (from android_plushie):  tools/sync_mikasa.sh
# Network: none. Writes only the files listed below in ~/mikasa/docs/scrolls/, and commits only those
# files in the ~/mikasa repo (anything else you have uncommitted there is left alone).
# Undo: cd ~/mikasa && git revert --no-edit HEAD
set -euo pipefail
cd "$(dirname "$0")/.."                      # android_plushie
MIKASA="${MIKASA_HOME:-$HOME/mikasa}"
DEST="$MIKASA/docs/scrolls"
[ -d "$DEST" ] || { echo "No scrolls folder at $DEST."; exit 1; }

declare -A FILES=(
  [docs/mikasa-scroll-plushie.md]=plushie.md
  [docs/PROCEDURES.md]=plushie-procedures.md
  [docs/templates/NEW_PET.md]=plushie-new-pet.md
  [docs/templates/NEW_TREE.md]=plushie-new-tree.md
  [docs/ASSET_PROMPTS.md]=plushie-asset-prompts.md
)
changed=()
for src in "${!FILES[@]}"; do
    dst="$DEST/${FILES[$src]}"
    [ -f "$src" ] || { echo "Missing $src, skipped."; continue; }
    if ! cmp -s "$src" "$dst" 2>/dev/null; then
        cp "$src" "$dst"
        changed+=("docs/scrolls/${FILES[$src]}")
        echo "updated  ${FILES[$src]}"
    fi
done
if [ ${#changed[@]} -eq 0 ]; then
    echo "Mikasa already has the latest. Nothing to do."
    exit 0
fi
VER=$(grep -oP 'versionName\s*=\s*"\K[^"]+' app/build.gradle.kts || echo "?")
git -C "$MIKASA" add -- "${changed[@]}"
git -C "$MIKASA" commit -m "scrolls: plushie $VER (${#changed[@]} file(s))" -- "${changed[@]}"
echo "Done. Mikasa's scrolls are up to date with app $VER."

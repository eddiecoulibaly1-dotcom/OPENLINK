#!/usr/bin/env bash
set -euo pipefail

ARCHIVE="${1:-}"
SKIP_PUSH="${2:-}"
BRANCH="import/full-p2-2-h"
TARGET="android/P2.2-H"

if [[ -z "$ARCHIVE" || ! -f "$ARCHIVE" ]]; then
  echo "Usage: $0 /path/to/OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy[_K2_Verifier].zip [--skip-push]" >&2
  exit 2
fi
if [[ "$SKIP_PUSH" != "" && "$SKIP_PUSH" != "--skip-push" ]]; then
  echo "Unknown option: $SKIP_PUSH" >&2
  exit 2
fi

ROOT="$(git rev-parse --show-toplevel 2>/dev/null)" || {
  echo "Run this script from inside the OPENLINK Git repository." >&2
  exit 2
}
cd "$ROOT"

EXPECTED_ORIGINAL="d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049"
EXPECTED_K2="ce01e44ca1dc3cd0ae6d71d17dd86940aa20c1bdcb1e627bbc990268831f951b"
ACTUAL="$(sha256sum "$ARCHIVE" | awk '{print $1}')"
if [[ "$ACTUAL" != "$EXPECTED_ORIGINAL" && "$ACTUAL" != "$EXPECTED_K2" ]]; then
  echo "Archive SHA-256 not recognized: $ACTUAL" >&2
  exit 3
fi

if [[ -n "$(git status --porcelain)" ]]; then
  echo "Working tree is not clean; commit/stash changes before importing." >&2
  exit 4
fi
CURRENT="$(git branch --show-current)"
if [[ "$CURRENT" != "main" && "$CURRENT" != "$BRANCH" ]]; then
  echo "Expected current branch main or $BRANCH; found $CURRENT." >&2
  exit 4
fi
if git show-ref --verify --quiet "refs/heads/$BRANCH"; then
  git switch "$BRANCH"
else
  git switch -c "$BRANCH" main
fi

if [[ -e "$TARGET" ]]; then
  echo "Refusing to overwrite existing $TARGET; inspect it before retrying." >&2
  exit 5
fi

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
unzip -q "$ARCHIVE" -d "$TMP"
SOURCE="$TMP/OPENLINK_RF_Mobile_P2_2_H"
if [[ ! -f "$SOURCE/settings.gradle.kts" ]]; then
  echo "Archive layout invalid: settings.gradle.kts missing at expected project root." >&2
  exit 6
fi
COUNT="$(find "$SOURCE" -type f | wc -l | tr -d ' ')"
if [[ "$COUNT" != "110" ]]; then
  echo "Expected 110 files; found $COUNT. Refusing partial import." >&2
  exit 6
fi
for REQUIRED in \
  app/build.gradle.kts \
  app/src/main/AndroidManifest.xml \
  app/src/main/java/com/openlinkrf/mobile/MainActivity.kt \
  scripts/verify_source.sh \
  docs/RESEARCH_P2_2H_UIDT.md; do
  [[ -f "$SOURCE/$REQUIRED" ]] || { echo "Required source missing: $REQUIRED" >&2; exit 6; }
done

mkdir -p "$(dirname "$TARGET")"
cp -a "$SOURCE" "$TARGET"
git add "$TARGET"
if ! git diff --cached --check; then
  echo "Warning: archive contains pre-existing trailing whitespace; source files are preserved byte-for-byte." >&2
fi
git commit -m "Import complete P2.2-H Android prototype source"
COMMIT="$(git rev-parse HEAD)"
echo "Imported $COUNT files into $TARGET on $BRANCH at $COMMIT."

if [[ "$SKIP_PUSH" == "--skip-push" ]]; then
  echo "Push skipped by explicit option; local commit is ready."
  exit 0
fi
if ! git remote get-url origin >/dev/null 2>&1; then
  echo "No origin remote configured; commit is local only: $COMMIT" >&2
  exit 7
fi
if git push -u origin "$BRANCH"; then
  echo "Pushed $BRANCH to origin."
else
  echo "Push failed; local commit remains available: $COMMIT" >&2
  exit 8
fi

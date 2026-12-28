#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$repo_root"

version_code="${1:-$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+)[[:space:]]*$/\1/p' app/build.gradle.kts)}"
if [[ ! "$version_code" =~ ^[1-9][0-9]*$ ]]; then
  echo "ERROR: could not determine a valid versionCode." >&2
  exit 1
fi

changelog="fastlane/metadata/android/en-US/changelogs/$version_code.txt"
if [[ ! -f "$changelog" ]] || ! grep -q '[^[:space:]]' "$changelog"; then
  echo "ERROR: $changelog is missing or empty." >&2
  exit 1
fi

char_count="$(wc -m < "$changelog" | tr -d '[:space:]')"
if (( char_count > 500 )); then
  echo "ERROR: $changelog has $char_count characters; the F-Droid limit is 500." >&2
  exit 1
fi

echo "OK: $changelog ($char_count/500 characters)"

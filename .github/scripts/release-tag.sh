#!/usr/bin/env bash
set -euo pipefail

if [[ ! "$GITHUB_REF_NAME" =~ ^v(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]; then
  echo "publish=false"
  exit 0
fi

major="${BASH_REMATCH[1]}"
minor="${BASH_REMATCH[2]}"
patch="${BASH_REMATCH[3]}"
if (( ${#major} > 4 || ${#minor} > 3 || ${#patch} > 3 )) ||
   (( 10#$major > 2099 || 10#$minor > 999 || 10#$patch > 999 )); then
  echo "::error::Version components exceed the supported version-code range." >&2
  exit 1
fi
if [[ "$(git cat-file -t "$GITHUB_REF")" != "tag" ]]; then
  echo "::error::Release tags must be annotated and contain the changelog." >&2
  exit 1
fi
notes="$(git for-each-ref --format='%(contents:subject)%(contents:body)' "$GITHUB_REF")"
if [[ ! "$notes" =~ [^[:space:]] ]]; then
  echo "::error::The tag annotation must contain the changelog." >&2
  exit 1
fi

echo "publish=true"
echo "version_name=${GITHUB_REF_NAME#v}"
echo "version_code=$((10#$major * 1000000 + 10#$minor * 1000 + 10#$patch + 1))"

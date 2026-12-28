#!/usr/bin/env bash
set -euo pipefail

if [[ ! "$GITHUB_REF_NAME" =~ ^v(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]; then
  echo "publish=false"
  exit 0
fi

version_name="$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)"[[:space:]]*$/\1/p' app/build.gradle.kts)"
version_code="$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+)[[:space:]]*$/\1/p' app/build.gradle.kts)"
if [[ -z "$version_name" || ! "$version_code" =~ ^[1-9][0-9]*$ ]] ||
   (( ${#version_code} > 10 )) ||
   (( 10#$version_code > 2100000000 )); then
  echo "::error::Could not determine a valid Android version from app/build.gradle.kts." >&2
  exit 1
fi
if [[ "$GITHUB_REF_NAME" != "v$version_name" ]]; then
  echo "::error::Tag $GITHUB_REF_NAME does not match app version $version_name." >&2
  exit 1
fi

echo "publish=true"
echo "version_name=$version_name"
echo "version_code=$version_code"

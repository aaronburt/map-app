#!/usr/bin/env bash
set -euo pipefail

major=$(tr -d '[:space:]' < version.txt)
since=$(git log --first-parent -1 --format=%H -- version.txt)
minor=$(git rev-list --first-parent --count "$since..HEAD")
if [ "$major" -eq 0 ]; then
  minor=$((minor + 1))
fi

echo "VERSION_NAME=$major.$minor"
echo "VERSION_CODE=$((major * 10000 + minor))"

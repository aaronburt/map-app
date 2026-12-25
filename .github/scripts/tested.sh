#!/usr/bin/env bash
set -euo pipefail

passed=false
head=$(gh api "repos/$GITHUB_REPOSITORY/commits/$GITHUB_SHA/pulls" --jq '[.[] | select(.merged_at != null and .base.ref == "main")][0].head.sha // empty')

if [ -n "$head" ]; then
  merged_tree=$(gh api "repos/$GITHUB_REPOSITORY/commits/$GITHUB_SHA" --jq .commit.tree.sha)
  tested_tree=$(gh api "repos/$GITHUB_REPOSITORY/commits/$head" --jq .commit.tree.sha)
  successes=$(gh api "repos/$GITHUB_REPOSITORY/commits/$head/check-runs?per_page=100&filter=latest" \
    --jq '[.check_runs[] | select(.app.slug == "github-actions" and .conclusion == "success") | .name] | unique | .[]')
  if [ "$merged_tree" = "$tested_tree" ]; then
    passed=true
    for name in "apk" "check" "device (29)" "device (36)"; do
      grep -qxF "$name" <<< "$successes" || passed=false
    done
  fi
fi

echo "passed=$passed"

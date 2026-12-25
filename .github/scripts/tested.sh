#!/usr/bin/env bash
set -euo pipefail

repo="repos/$GITHUB_REPOSITORY"
passed=false
run=
pull=$(gh api "$repo/commits/$GITHUB_SHA/pulls" --jq '[.[] | select(.merged_at != null and .base.ref == "main")][0] // empty | [.head.sha, .head.repo.full_name // ""] | @tsv')

if [ -n "$pull" ]; then
  IFS=$'\t' read -r head source <<< "$pull"
  merged_tree=$(gh api "$repo/commits/$GITHUB_SHA" --jq .commit.tree.sha)
  tested_tree=$(gh api "$repo/commits/$head" --jq .commit.tree.sha)
  if [ "$merged_tree" = "$tested_tree" ]; then
    successes=$(gh api "$repo/commits/$head/check-runs?per_page=100&filter=latest" \
      --jq '[.check_runs[] | select(.app.slug == "github-actions" and .conclusion == "success") | .name] | unique | .[]')
    passed=true
    for name in "apk" "check" "device (29)" "device (36)"; do
      grep -qxF "$name" <<< "$successes" || passed=false
    done
    if [ "$passed" = true ] && [ "$source" = "$GITHUB_REPOSITORY" ]; then
      candidate=$(gh api "$repo/actions/runs?head_sha=$head&event=pull_request&status=success" \
        --jq '[.workflow_runs[] | select(.path == ".github/workflows/build.yml" and .head_repository.full_name == .repository.full_name)][0].id // empty')
      if [ -n "$candidate" ]; then
        run=$(gh api "$repo/actions/runs/$candidate/artifacts?per_page=100" \
          --jq "[.artifacts[] | select(.name == \"unsigned-$VERSION_NAME\" and (.expired | not))][0] | .workflow_run.id // empty")
      fi
    fi
  fi
fi

echo "passed=$passed"
echo "run=$run"

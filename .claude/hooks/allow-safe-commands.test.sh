#!/usr/bin/env bash
# Tests for allow-safe-commands.sh. Run with: bash .claude/hooks/allow-safe-commands.test.sh
# Add an allow or ask case whenever the allowlist changes. Needs jq and git; works with bash 3.2.

set -u

# Inherited repository or config overrides would redirect the scratch setup into another repo.
for var in $(compgen -e | grep '^GIT_'); do
    unset "$var"
done

command -v jq >/dev/null 2>&1 || { echo "jq is required"; exit 1; }

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"
project="$(cd "$here/../.." && pwd -P)"
hook="$here/allow-safe-commands.sh"

# The scratch repository and its worktrees are siblings under a temporary directory, so a
# directory next to the worktrees is really outside the repository.
base="$(mktemp -d)" || exit 1
trap 'rm -rf "$base"' EXIT
base="$(cd "$base" && pwd -P)"
scratch="$base/repo"
worktrees="$base/repo-worktrees"
registered="$worktrees/feature-x"
unregistered="$worktrees/other"
lookalike="$worktrees/feature-x-evil"
decoy="$base/elsewhere/feature-x"
outside="$base/outside"
newline_project="$scratch"$'\n'

git_scratch() {
    git -C "$scratch" -c user.name=test -c user.email=test@example.com "$@"
}

mkdir -p "$scratch" "$worktrees" "$unregistered" "$lookalike" "$decoy" "$outside" "$base/repo-evil"
git init -q "$scratch" >/dev/null
git_scratch commit -q --allow-empty -m init
git_scratch worktree add -q -b x "$registered" >/dev/null 2>&1
mkdir -p "$registered/sub"
ln -s "$registered" "$scratch/link-to-worktree"
ln -s "$outside" "$scratch/link-outside"
ln -s "$outside" "$registered/link-outside"
ln -s "$unregistered" "$scratch/link-to-unregistered"
ln -s "$outside" "$base/link-project-outside"

# Registered worktrees that are no longer valid checkouts, or whose path forges a record
newline_path="$worktrees/feature"$'\n'"worktree $base/elsewhere"
git_scratch worktree add -q -b nl "$newline_path" >/dev/null 2>&1
recreated="$worktrees/recreated"
git_scratch worktree add -q -b recreated "$recreated" >/dev/null 2>&1
rm -rf "$recreated"
mkdir -p "$recreated"
separate="$worktrees/separate"
git_scratch worktree add -q -b separate "$separate" >/dev/null 2>&1
rm -rf "$separate"
mkdir -p "$separate"
git init -q --separate-git-dir="$scratch/.git" "$separate" >/dev/null 2>&1
swapped="$worktrees/swapped"
git_scratch worktree add -q -b swapped "$swapped" >/dev/null 2>&1
rm -rf "$swapped"
ln -s "$outside" "$swapped"
removed="$worktrees/removed"
git_scratch worktree add -q -b removed "$removed" >/dev/null 2>&1
rm -rf "$removed"
mkdir -p "$base/elsewhere/sub"
# A recreated sibling holding a copy of another registered worktree's ".git" file
copied="$worktrees/copied"
git_scratch worktree add -q -b copied "$copied" >/dev/null 2>&1
rm -rf "$copied"
mkdir -p "$copied"
cp "$registered/.git" "$copied/.git"
# A worktree whose back-link is relative to its admin directory (as "git worktree add
# --relative-paths" writes it). Resolved against the hook's own working directory ($deep) instead,
# the same path points at the recreated sibling that holds a copy of its ".git" file.
rel_worktree="$scratch/relative"
git_scratch worktree add -q -b relative "$rel_worktree" >/dev/null 2>&1
printf '../../../relative/.git\n' > "$scratch/.git/worktrees/relative/gitdir"
deep="$base/x/y/z"
mkdir -p "$deep"
rel_copy="$base/relative"
git_scratch worktree add -q -b relative-copy "$rel_copy" >/dev/null 2>&1
rm -rf "$rel_copy"
mkdir -p "$rel_copy"
cp "$rel_worktree/.git" "$rel_copy/.git"
# Directories named like a trusted one plus a trailing newline, which command substitution strips
newline_registered="$registered"$'\n'
for dir in "$newline_project" "$newline_registered"; do
    mkdir -p "$dir"
    printf '#!/bin/sh\n' > "$dir/gradlew"
    chmod +x "$dir/gradlew"
done
ln -s "$newline_registered" "$base/link-to-newline"

failures=0
total=0

# Prints the hook's stdout, or "EXIT:<code>" when the hook doesn't exit with 0.
run_hook() {
    local cmd="$1" cwd="${2-$project}" project_dir="${3-$project}"
    local payload output code
    payload="$(jq -cn --arg c "$cmd" --arg d "$cwd" '{tool_input: {command: $c}, cwd: $d}')"
    output="$(printf '%s' "$payload" |
        (cd "${hook_workdir:-$PWD}" && CLAUDE_PROJECT_DIR="$project_dir" bash "$hook"))"
    code=$?
    if [[ $code -ne 0 ]]; then
        echo "EXIT:$code"
    else
        printf '%s' "$output"
    fi
}

fail() {
    echo "FAIL: $1"
    failures=$((failures + 1))
}

expect_allow() {
    total=$((total + 1))
    local output
    output="$(run_hook "$@")"
    if [[ "$(jq -r '.permissionDecision' <<< "$output" 2>/dev/null)" != "allow" \
        || "$(jq -r '.hookSpecificOutput.permissionDecision' <<< "$output" 2>/dev/null)" \
        != "allow" ]]; then
        fail "expected allow: $1 (cwd: ${2-$project})"
    fi
}

expect_ask() {
    total=$((total + 1))
    local output
    output="$(run_hook "$@")"
    [[ -z "$output" ]] || fail "expected ask: $1 (cwd: ${2-$project})"
}

# Allowed commands
expect_allow "./gradlew test"
expect_allow "./gradlew app:assembleDebug"
expect_allow "./gradlew :feature:main:compileDebugKotlin"
expect_allow "./gradlew :feature:main:test"
expect_allow "./gradlew app:assembleDebug test lint --continue"
expect_allow "git status -sb"
expect_allow "git --no-pager diff origin/main...HEAD"
expect_allow "git log --oneline -n5"
expect_allow "git show --stat HEAD"
expect_allow "git log --oneline origin/main --grep=keyword"
expect_allow "git fetch origin main"
expect_allow "git branch --show-current"
expect_allow "git branch -r"
expect_allow "git worktree list"
expect_allow "git worktree list --porcelain"
expect_allow "gh pr view 12 --json state"
expect_allow "gh pr list --state=merged --limit=20"
expect_allow "gh pr list --head feature/x --state=all --json number,state,headRefOid,mergedAt"
expect_allow "gh pr list --state=all --limit=200 --search keyword"
expect_allow "gh issue list --state=all --limit=20 --label=architecture --search keyword"
expect_allow "gh issue view 12 --json title,body,blockedBy,parent,subIssues"
expect_allow "gh issue view 12 --json id --jq .id"
expect_allow "gh project view 1 --owner Tosunyan --format json --jq .id"
expect_ask "gh issue view 1 --json id --jq env"
expect_ask "gh project view 1 --owner Tosunyan --format json --jq env.GH_TOKEN"
expect_allow "gh project item-list 1 --owner Tosunyan --format json --limit 200"
expect_allow "gh project field-list 1 --owner Tosunyan --format json"
expect_allow "ls .claude"
expect_allow "pwd"

# Commands that need a prompt
expect_ask "./gradlew assembleRelease"
expect_ask "./gradlew lintFix"
expect_ask "./gradlew lintF"
expect_ask "./gradlew publish"
expect_ask "./gradlew -Pfoo=1 test"
expect_ask "./gradlew --init-script x.gradle test"
expect_ask "./gradlew test --tests Foo" # known gap: filtered test runs prompt
expect_ask "git push"
expect_ask "git commit -m x"
expect_ask "git checkout main"
expect_ask "git switch -c x"
expect_ask "git branch newbranch"
expect_ask "git fetch --tags"
expect_ask "git fetch origin +a:b"
expect_ask "git worktree add p"
expect_ask "git worktree remove p"
expect_ask "git worktree prune"
expect_ask "git worktree list extra-arg"
expect_ask "git worktree list --expire=now"
expect_ask "git diff /etc/passwd"
expect_ask "git diff ../x"
expect_ask "git log -- ../x"
expect_ask "ls ~"
expect_ask "gh pr merge 1"
expect_ask "gh pr comment 1"
expect_ask "gh pr view 1 --web"
expect_ask "gh issue create --title x"
expect_ask "gh issue close 1"
expect_ask "gh project item-edit --id x"
expect_ask "gh project item-add 1 --owner Tosunyan --url x"
expect_ask "gh project item-list 1 --owner Tosunyan --web"
expect_ask "rm -rf x"
expect_ask "cat x"
expect_ask "./gradlew test; rm x"
expect_ask "git log | cat"
expect_ask "git log > f"
expect_ask "git log \$(pwd)"
expect_ask "git log \"x\""
expect_ask "ls *"
expect_ask "git log #x"
expect_ask "$(printf 'git log\nrm x')"

# Working directories: trusted only inside the project or a registered worktree
expect_allow "git status" "$project"
expect_allow "git status" "$project/.claude"
expect_ask "git status" "/tmp"
expect_ask "git status" "${project}-evil"
expect_ask "git status" "$project/does-not-exist"
expect_ask "git status" "$base/repo-evil" "$scratch"
expect_allow "git status" "$scratch" "$scratch"
expect_allow "git status" "$registered" "$scratch"
expect_allow "git status" "$registered/sub" "$scratch"
expect_allow "git status" "$scratch/link-to-worktree" "$scratch"
expect_allow "git status" "$registered" "$registered"
expect_ask "git status" "$unregistered" "$scratch"
expect_ask "git status" "$lookalike" "$scratch"
expect_ask "git status" "$decoy" "$scratch"
expect_ask "git status" "$outside" "$scratch"
expect_ask "git status" "$scratch/link-outside" "$scratch"
expect_ask "git status" "$scratch/link-to-unregistered" "$scratch"
expect_ask "git status" "$registered/link-outside" "$scratch"
expect_ask "git status" "$registered" "$base/does-not-exist"
expect_ask "git status" "$newline_path" "$scratch"
expect_ask "git status" "$base/elsewhere" "$scratch"
expect_ask "git status" "$base/elsewhere/sub" "$scratch"
expect_ask "git status" "$recreated" "$scratch"
expect_ask "git status" "$separate" "$scratch"
expect_ask "git status" "$separate" "$separate"
expect_ask "git status" "$registered" "$separate"
expect_ask "git status" "$swapped" "$scratch"
expect_ask "git status" "$outside" "$scratch"
expect_ask "git status" "$removed" "$scratch"
expect_ask "git status" "$copied" "$scratch"
expect_ask "git status" "$copied" "$copied"
expect_ask "git status" "$copied" "$registered"
expect_allow "git status" "$rel_worktree" "$scratch"
hook_workdir="$deep"
expect_ask "git status" "$rel_copy" "$scratch"
expect_allow "git status" "$rel_worktree" "$scratch"
hook_workdir=
expect_allow "git status" "$registered" "$registered"

# A session rooted in a worktree trusts the main checkout and registered siblings, and nothing
# once its own directory stops being a live checkout
printf '#!/bin/sh\n' > "$recreated/gradlew"
chmod +x "$recreated/gradlew"
printf '#!/bin/sh\n' > "$outside/gradlew"
chmod +x "$outside/gradlew"
expect_allow "./gradlew test" "$registered/sub" "$registered"
expect_allow "./gradlew test" "$scratch" "$registered"
expect_ask "git status" "$unregistered" "$registered"
expect_ask "git status" "$outside" "$registered"
expect_ask "git status" "$registered/link-outside" "$registered"
expect_ask "./gradlew test" "$recreated" "$recreated"
expect_ask "./gradlew test" "$recreated" "$registered"
expect_ask "./gradlew test" "$swapped" "$swapped"
expect_ask "./gradlew test" "$removed" "$removed"
expect_ask "./gradlew test" "$base/link-project-outside" "$base/link-project-outside"
expect_ask "./gradlew test" "$outside" "$base/link-project-outside"
expect_ask "./gradlew test" "$outside" "$outside"

expect_ask "./gradlew test" "$newline_project" "$scratch"
expect_ask "./gradlew test" "$newline_project" "$newline_project"
expect_ask "./gradlew test" "$newline_registered" "$scratch"
expect_ask "./gradlew test" "$base/link-to-newline" "$scratch"
expect_ask "./gradlew test" "$base/link-to-newline"

# Malformed input never produces a decision or a failure
total=$((total + 1))
output="$(printf 'not json' | CLAUDE_PROJECT_DIR="$project" bash "$hook")"
code=$?
[[ $code -eq 0 && -z "$output" ]] || fail "malformed JSON should exit 0 without output"

expect_ask ""

echo "$((total - failures))/$total passed"
[[ $failures -eq 0 ]]

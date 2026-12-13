#!/usr/bin/env bash
# PreToolUse hook shared by Claude Code and GitHub Copilot CLI (both read .claude/settings.json).
# Auto-approves a small allowlist of safe, single shell commands. Anything else gets no decision, so
# the normal permission prompt is shown. Copilot denies the tool call if this hook fails, so it must
# always exit 0 and only ever print an "allow" decision.
#
# Options are checked against per-command allowlists rather than denylists: git and Gradle accept
# abbreviated and bundled options, so blocking known-dangerous flags by prefix is not reliable.

trap 'exit 0' ERR

command -v jq >/dev/null 2>&1 || exit 0

input="$(cat)"
cmd="$(jq -r '.tool_input.command // empty' <<< "$input" 2>/dev/null)" || exit 0
[[ -n "$cmd" ]] || exit 0

# Relative paths are only trusted inside the checkout or a registered worktree of it, and the
# working directory can move with an approved "cd". Paths are canonicalized first, so symlinks and
# prefix look-alikes ("<project>-evil") are not trusted. Any failure means no decision.
# Command substitution strips trailing newlines, so every path is read with a sentinel "x" that is
# removed afterwards, and paths containing control characters are never trusted.
cwd="$(jq -j '.cwd // empty' <<< "$input" 2>/dev/null; printf x)" || exit 0
cwd="${cwd%x}"
project="${CLAUDE_PROJECT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"
[[ -n "$cwd" && ! "$cwd" =~ [[:cntrl:]] ]] || exit 0

# Prints the canonical absolute path of directory $1 without losing trailing newlines. Fails when
# the directory doesn't exist or the path contains control characters.
canonical_path() {
    local out
    out="$(cd "$1" 2>/dev/null || exit 1; pwd -P; printf x)" || return 1
    out="${out%x}"
    out="${out%$'\n'}"
    [[ -n "$out" && ! "$out" =~ [[:cntrl:]] ]] || return 1
    printf '%s' "$out"
}

cwd="$(canonical_path "$cwd")" || exit 0
project="$(canonical_path "$project")" || exit 0

# Succeeds when the first path equals the second or lies below it.
is_within() {
    [[ "$1" == "$2" || "$1" == "$2"/* ]]
}

# Prints the canonical absolute path of the common git directory of the checkout at $1.
common_dir() {
    local dir
    dir="$(git -C "$1" rev-parse --git-common-dir 2>/dev/null)" || return 1
    [[ "$dir" == /* ]] || dir="$1/$dir"
    canonical_path "$dir"
}

# Succeeds when $1 is a live checkout of this repository: its path is canonical (not replaced by a
# symlink), it has its own ".git", is the top level of its checkout and shares the common git
# directory with the project. A stale registration whose directory was deleted and recreated, or
# replaced by a link to an unrelated directory, fails these checks.
is_checkout_of_project() {
    local path="$1" canonical toplevel
    canonical="$(canonical_path "$path")" || return 1
    [[ "$canonical" == "$path" && -e "$path/.git" ]] || return 1
    toplevel="$(git -C "$path" rev-parse --show-toplevel 2>/dev/null)" || return 1
    toplevel="$(canonical_path "$toplevel")" || return 1
    [[ "$toplevel" == "$path" ]] || return 1
    [[ -n "$project_common_dir" && "$(common_dir "$path")" == "$project_common_dir" ]] || return 1
    # A linked worktree's git directory lives under "<common-dir>/worktrees/". A directory that was
    # recreated with "git init --separate-git-dir=<main>/.git" shares the main one instead.
    local gitdir
    gitdir="$(git -C "$path" rev-parse --git-dir 2>/dev/null)" || return 1
    [[ "$gitdir" == /* ]] || gitdir="$path/$gitdir"
    gitdir="$(canonical_path "$gitdir")" || return 1
    if [[ "$path" == "$main_worktree" ]]; then
        [[ "$gitdir" == "$project_common_dir" ]]
        return
    fi
    [[ "$gitdir" == "$project_common_dir"/worktrees/* ]] || return 1
    # The admin directory must point back at this checkout's own ".git". A copy of another
    # worktree's ".git" file in a recreated directory points at that worktree's admin directory.
    local backlink
    backlink="$(cat "$gitdir/gitdir" 2>/dev/null; printf x)" || return 1
    backlink="${backlink%x}"
    backlink="${backlink%$'\n'}"
    [[ "$backlink" == */.git ]] || return 1
    # Git may store the back-link relative to the admin directory.
    [[ "$backlink" == /* ]] || backlink="$gitdir/$backlink"
    backlink="$(canonical_path "${backlink%/.git}")" || return 1
    [[ "$backlink/.git" == "$path/.git" ]]
}

# Known limit: trust is anchored on the project directory (CLAUDE_PROJECT_DIR). If that directory
# itself is deleted and replaced with an unrelated repository or a symlink to one, the hook can't
# detect it; that takes filesystem changes, which are still prompted.
# The project directory gets the same validation as every other checkout, so a session rooted in a
# worktree that was deleted and recreated, or replaced by a link, trusts nothing. Worktrees are
# listed through the project's own repository, which makes the check symmetric: from the main
# checkout or from any worktree, the project and its registered siblings are trusted only when each
# is a live checkout, and the working directory must lie within one of them. Fails closed.
is_trusted_dir() {
    project_common_dir="$(common_dir "$project")" || return 1
    # The first listed worktree is the main checkout.
    main_worktree=""
    IFS= read -r -d '' main_worktree < <(git -C "$project" worktree list --porcelain -z 2>/dev/null)
    main_worktree="${main_worktree#worktree }"
    is_checkout_of_project "$project" || return 1
    local field path="" prunable=false project_listed=false cwd_trusted=false
    # NUL-separated output keeps paths containing newlines from forging extra records. An empty
    # field ends a record.
    while IFS= read -r -d '' field; do
        case "$field" in
            "worktree "*) path="${field#worktree }" ;;
            prunable*) prunable=true ;;
            "")
                if [[ -n "$path" && "$prunable" == false ]] && is_checkout_of_project "$path"; then
                    [[ "$path" == "$project" ]] && project_listed=true
                    is_within "$cwd" "$path" && cwd_trusted=true
                fi
                path="" prunable=false
                ;;
        esac
    done < <(git -C "$project" worktree list --porcelain -z 2>/dev/null)
    [[ "$project_listed" == true && "$cwd_trusted" == true ]]
}

is_trusted_dir || exit 0

# Reject chaining, pipes, redirection, substitution, expansion, quoting, globs, comments and
# multi-line commands. Quotes would hide options from the checks below, and globs could expand to
# option-like file names.
readonly UNSAFE_CHARS=$'[][;&|<>`$(){}\\\'"*?#]'
[[ "$cmd" =~ $UNSAFE_CHARS ]] && exit 0
[[ "$cmd" == *$'\n'* || "$cmd" == *$'\r'* ]] && exit 0

read -ra args <<< "$cmd"
set -- "${args[@]}"

# Succeeds when every option-like argument (starting with "-") fully matches the given regex.
options_match() {
    local pattern="^($1)$"
    shift
    local arg
    for arg in "$@"; do
        [[ "$arg" == -* && ! "$arg" =~ $pattern ]] && return 1
    done
    return 0
}

# Succeeds when every non-option argument fully matches the given regex.
positionals_match() {
    local pattern="^($1)$"
    shift
    local arg
    for arg in "$@"; do
        [[ "$arg" == -* || "$arg" =~ $pattern ]] || return 1
    done
    return 0
}

# Succeeds when no non-option argument points outside the working tree (absolute, home or
# drive-qualified paths). Without this, "git diff" silently switches to --no-index mode for outside
# paths and prints arbitrary files; "~" would expand to the home directory.
paths_in_repo() {
    local arg
    for arg in "$@"; do
        [[ "$arg" == -* ]] && continue
        [[ "$arg" == /* || "$arg" == '~'* || "$arg" =~ ^[A-Za-z]: \
            || "$arg" =~ (^|/)\.\.(/|$) ]] && return 1
    done
    return 0
}

readonly HISTORY_OPTIONS='--|-p|-s|-c|-m|-w|-M|-C|-[0-9]+|-n[0-9]*|-U[0-9]+|--unified=[0-9]+'\
'|--max-count=[0-9]+|--stat|--shortstat|--numstat|--name-only|--name-status|--summary|--patch'\
'|--no-patch|--raw|--cached|--staged|--oneline|--graph|--decorate|--no-decorate|--all|--reverse'\
'|--merges|--no-merges|--first-parent|--follow|--abbrev-commit|--color|--no-color|--word-diff'\
'|--ignore-all-space|--ignore-space-change|--find-renames|--format=[^ ]*|--pretty=[^ ]*'\
'|--date=[a-z-]+|--since=[^ ]+|--until=[^ ]+|--after=[^ ]+|--before=[^ ]+|--author=[^ ]+'\
'|--grep=[^ ]+|-S[^ ]+|-G[^ ]+|-e|--numbered|--email'

is_safe_git() {
    [[ "$1" == "--no-pager" ]] && shift
    local sub="$1"
    shift

    case "$sub" in
        diff | log | show | shortlog)
            options_match "$HISTORY_OPTIONS" "$@" && paths_in_repo "$@"
            ;;
        status)
            options_match '-[sbv]+|--short|--branch|--long|--verbose|--porcelain(=v[12])?'\
'|--ignored|-u(no|normal|all)?|--untracked-files(=(no|normal|all))?' "$@"
            ;;
        blame)
            options_match '--|-w|-s|-e|-M|-C|-L[0-9,+-]+|--date=[a-z-]+|--show-email'\
'|--porcelain' "$@"
            ;;
        describe)
            options_match '--tags|--all|--always|--long|--dirty|--abbrev=[0-9]+' "$@"
            ;;
        rev-parse)
            options_match '--|-q|--quiet|--verify|--short(=[0-9]+)?|--abbrev-ref'\
'|--symbolic-full-name|--show-toplevel|--git-dir|--is-inside-work-tree' "$@"
            ;;
        merge-base)
            options_match '--all|--is-ancestor|--fork-point' "$@"
            ;;
        ls-files)
            options_match '--|-[cdmosuiz]+|--cached|--deleted|--modified|--others|--stage'\
'|--unmerged|--ignored|--exclude-standard' "$@"
            ;;
        check-ignore)
            options_match '--|-v|-n|--verbose|--non-matching|--no-index' "$@"
            ;;
        show-ref)
            options_match '-s|--heads|--tags|--head|--verify|--hash' "$@"
            ;;
        grep)
            options_match '--|-[nilLcwvEFhHI]+|-e|-[ABC][0-9]*|--line-number|--ignore-case'\
'|--files-with-matches|--count|--word-regexp|--invert-match|--extended-regexp|--fixed-strings'\
'|--cached|--untracked|--heading|--break|--and|--or|--not|--all-match|--context=[0-9]+'\
'|--after-context=[0-9]+|--before-context=[0-9]+|--max-depth=[0-9]+' "$@"
            ;;
        fetch)
            # Positionals are plain remote/branch names; refspecs (with ":" or a leading "+") can
            # overwrite branches. --tags and --prune are excluded: they can create or delete local
            # tags.
            options_match '-q|-v|--all|--no-tags|--quiet|--verbose|--dry-run' "$@" \
                && positionals_match '[A-Za-z0-9._/-]+' "$@"
            ;;
        branch)
            options_match '-a|-r|-v|-vv|--all|--remotes|--list|--show-current|--no-color'\
'|--format=[^ ]*' "$@" \
                || return 1
            # A positional argument creates a branch unless it is a pattern for --list.
            local arg
            for arg in "$@"; do
                [[ "$arg" == -* ]] || { [[ " $* " == *" --list "* ]] && return 0 || return 1; }
            done
            return 0
            ;;
        remote)
            [[ $# -eq 0 || "$*" == "-v" ]]
            ;;
        worktree)
            [[ "$1" == "list" ]] || return 1
            shift
            options_match '--porcelain|-v|--verbose' "$@" && positionals_match '' "$@"
            ;;
        *)
            return 1
            ;;
    esac
}

# Succeeds when every --jq/-q expression is a plain field path. A jq program can read the
# environment (env, $ENV) and print secrets such as GH_TOKEN.
jq_paths_only() {
    local prev=""
    local arg
    for arg in "$@"; do
        if [[ "$prev" == "--jq" || "$prev" == "-q" ]]; then
            [[ "$arg" =~ ^\.[A-Za-z0-9_.]*$ ]] || return 1
        fi
        prev="$arg"
    done
    return 0
}

is_safe_gh() {
    case "$1 $2" in
        "pr view" | "pr diff" | "pr list" | "pr checks" | "pr status" | "issue view" \
            | "issue list" \
            | "run view" | "run list" | "repo view")
            shift 2
            jq_paths_only "$@" || return 1
            # Exclude --web, which opens a browser.
            options_match '-R|--repo=[^ ]+|-c|--comments|--json|--jq|-q|--limit=[0-9]+|-L'\
'|--state=[a-z]+'\
'|-s|--patch|--name-only|--log|--log-failed|--color=[a-z]+|--branch=[^ ]+|-b|--author=[^ ]+|-A'\
'|--label=[^ ]+|-l|--head|-H|--search|-S' "$@"
            ;;
        "project view" | "project list" | "project item-list" | "project field-list")
            shift 2
            jq_paths_only "$@" || return 1
            options_match '--owner(=[^ ]+)?|--format(=json)?|--limit(=[0-9]+)?|--jq|-q' "$@"
            ;;
        *)
            return 1
            ;;
    esac
}

# Only build, test and inspection tasks. Gradle matches task names case-insensitively and expands
# camel-case abbreviations (e.g. "lintF" runs lintFix), so the allowlist must be exact: no
# open-ended suffix may follow a prefix that other tasks share. Release assembly is excluded because
# it signs the APK and can upload Crashlytics mapping files; lintFix is excluded because it edits
# sources.
readonly GRADLE_TASK='(:?[A-Za-z0-9_-]+:)*(assembleDebug[A-Za-z0-9]*|test[A-Za-z0-9]*'\
'|compile[A-Za-z0-9]*|lint|lintDebug|lintRelease|lintVital[A-Za-z0-9]*|lintAnalyze[A-Za-z0-9]*'\
'|check|tasks|dependencies|projects|help)'
readonly GRADLE_OPTIONS='-q|-i|--quiet|--info|--stacktrace|--offline|--continue|--no-daemon'\
'|--rerun-tasks|--parallel|--build-cache|--no-build-cache|--dry-run|--console=(plain|rich|auto'\
'|verbose)|--warning-mode=(all|fail|summary|none)'

is_safe_gradle() {
    local arg
    for arg in "$@"; do
        if [[ "$arg" == -* ]]; then
            [[ "$arg" =~ ^($GRADLE_OPTIONS)$ ]] || return 1
        else
            [[ "$arg" =~ ^($GRADLE_TASK)$ ]] || return 1
        fi
    done
    return 0
}

is_safe() {
    case "$1" in
        ./gradlew) shift; is_safe_gradle "$@" ;;
        git) shift; is_safe_git "$@" ;;
        gh) shift; is_safe_gh "$@" ;;
        ls) paths_in_repo "$@" ;;
        pwd) return 0 ;;
        *) return 1 ;;
    esac
}

if is_safe "$@"; then
    reason="Allowed by .claude/hooks/allow-safe-commands.sh"
    # Copilot reads the top-level fields; Claude Code reads hookSpecificOutput.
    jq -cn --arg reason "$reason" '{
        permissionDecision: "allow",
        permissionDecisionReason: $reason,
        hookSpecificOutput: {
            hookEventName: "PreToolUse",
            permissionDecision: "allow",
            permissionDecisionReason: $reason
        }
    }'
fi

exit 0

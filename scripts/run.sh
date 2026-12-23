#!/usr/bin/env bash
#
# Starts a loader's dev game (or server) with only the scripts you name, instead of the tests test.sh leaves behind.
#
#   ./scripts/run.sh my.tsn              fabric
#   ./scripts/run.sh my.tsn paper        another loader: fabric, neoforge or paper
#   ./scripts/run.sh a.tsn b.tsn         several scripts
#
# The scripts are linked into the loader's dev scripts folder, not copied, so the game always reads the file you edit.
# Whatever else is in that folder is taken out first: links and copies of tests are deleted, anything else is
# moved to scripts-backup next to it.
#
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
usage(){ echo "usage: $0 <script.tsn>... [fabric|neoforge|paper]" >&2; exit 2; }

loader=fabric
scripts=()
for arg in "$@"; do
    case "$arg" in
        fabric|neoforge|paper) loader="$arg";;
        -*) usage;;
        *)  [ -f "$arg" ] || { echo "no such script: $arg" >&2; exit 2; }
            scripts+=("$(realpath "$arg")");;
    esac
done
[ ${#scripts[@]} -gt 0 ] || usage

case "$loader" in
    paper) data="$ROOT/src/paper/run/plugins/Tums"; task=":paper:runServer";;
    *)     data="$ROOT/src/$loader/run/tums";       task=":$loader:runClient";;
esac
dir="$data/scripts"
mkdir -p "$dir"
dir="$(realpath "$dir")"

# checked before anything is touched
duplicate="$(for s in "${scripts[@]}"; do basename "$s"; done | sort | uniq -d | head -1)"
[ -z "$duplicate" ] || { echo "two scripts are named $duplicate" >&2; exit 2; }
for s in "${scripts[@]}"; do
    [ "$(dirname "$s")" != "$dir" ] || { echo "$s is in the folder this empties, keep it somewhere else" >&2; exit 2; }
done

backup="$data/scripts-backup/$(date +%Y%m%d-%H%M%S)"
for file in "$dir"/*; do
    if [ -L "$file" ]; then rm "$file"
    elif [ ! -f "$file" ]; then continue   # folders are not loaded
    elif cmp -s "$file" "$ROOT/tests/$(basename "$file")"; then rm -f "$file"
    else
        mkdir -p "$backup"
        mv "$file" "$backup/"
        echo "moved $(basename "$file") to ${backup#"$ROOT"/}"
    fi
done
for s in "${scripts[@]}"; do ln -s "$s" "$dir/"; done

echo "== $loader: ${#scripts[@]} script(s), $task"
cd "$ROOT"
exec ./gradlew "$task"

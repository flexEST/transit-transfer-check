#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
run() { rc=0; java TransferCheck.java "$@" > "$tmp/out" 2> "$tmp/err" || rc=$?; }
run examples/legs.tsv examples/walks.tsv 3
test "$rc" -eq 1
diff -u examples/expected.tsv "$tmp/out"
sed -n '1,3p' examples/legs.tsv >"$tmp/pass.tsv"
run "$tmp/pass.tsv" examples/walks.tsv 6
test "$rc" -eq 0
grep -E '0[[:space:]]OK$' "$tmp/out" >/dev/null
run "$tmp/pass.tsv" examples/walks.tsv 7
test "$rc" -eq 1
grep -E -- '-1[[:space:]]MISSED$' "$tmp/out" >/dev/null
sed 's/D1@00:29/D0@00:29/' examples/legs.tsv >"$tmp/invalid.tsv"
run "$tmp/invalid.tsv" examples/walks.tsv 3
test "$rc" -eq 2
test ! -s "$tmp/out"
grep -F 'next-day marker' "$tmp/err" >/dev/null
sed 's/overnight	2/overnight	3/' examples/legs.tsv >"$tmp/gap.tsv"
run "$tmp/gap.tsv" examples/walks.tsv 3
test "$rc" -eq 2
grep -F 'leg numbers must be contiguous' "$tmp/err" >/dev/null
run examples/legs.tsv examples/walks.tsv -1
test "$rc" -eq 2
grep -F 'invalid number' "$tmp/err" >/dev/null
printf 'PASS: 6 end-to-end transfer checks\n'

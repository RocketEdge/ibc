#!/usr/bin/env bash
# This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
# Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): the runner of the fork's
# plain-Java tests, which build.yml and release.yml call (docs/changes.md, 2026-12-06).
#
# Runs the fork's plain-Java tests: compiles every test/**/*.java against target/classes (from
# the Ant build) and the IB Gateway jars, then runs every one of them as a test class, headless.
# Every test class runs even when an earlier one fails; the exit status is 1 when any failed,
# non-zero when compilation fails, and 2 before anything runs when a test would silently never
# run: when test/ holds no .java file (no test class ran), or when a .java file is not named
# *Test.java (this runner runs only *Test classes, so a helper belongs inside a test class).
# test/RunTestsScriptTest.java checks both refusals.
# build.yml and release.yml call this script after `ant ... dist`; it is the one place the
# test commands live, so a new test class cannot be compiled and then silently never run.
# test/ is not shipped: the zips hold resources/** and LICENSE.txt, the jar src/ only.
#
# Usage (from the repository root, after the Ant build): bash test/run-tests.sh <jar directory>
#   <jar directory>  the directory holding the IB Gateway jars ($IBC_BIN in CI)
set -euo pipefail

jars="${1:?usage: test/run-tests.sh <directory of the IB Gateway jars>}"
mapfile -t sources < <(find test -name '*.java' | sort)
if [ "${#sources[@]}" -eq 0 ]; then
  echo "run-tests.sh: no test class ran: test/ holds no .java file" >&2
  exit 2
fi
misnamed=()
for source in "${sources[@]}"; do
  case "${source}" in
    *Test.java) ;;
    *) misnamed+=("${source}") ;;
  esac
done
if [ "${#misnamed[@]}" -ne 0 ]; then
  echo "run-tests.sh: not named *Test.java, so it would compile and never run (move it into a test class): ${misnamed[*]}" >&2
  exit 2
fi

mkdir -p target/test-classes
javac --release 17 -encoding UTF-8 -cp "target/classes:${jars}/*" -d target/test-classes "${sources[@]}"

status=0
for source in "${sources[@]}"; do
  test_class="${source#test/}"
  test_class="${test_class%.java}"
  test_class="${test_class//\//.}"
  java -Djava.awt.headless=true -cp "target/classes:target/test-classes:${jars}/*" "${test_class}" || status=1
done
exit "${status}"

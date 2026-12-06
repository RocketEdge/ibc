#!/usr/bin/env bash
# Runs the fork's plain-Java tests: compiles every test/**/*.java against target/classes (from
# the Ant build) and the IB Gateway jars, then runs every test/**/*Test.java class headless.
# Every test class runs even when an earlier one fails; the exit status is 1 when any failed
# (and non-zero when compilation fails, including when test/ holds no sources at all).
# build.yml and release.yml call this script after `ant ... dist`; it is the one place the
# test commands live, so a new test class cannot be compiled and then silently never run.
# test/ is not shipped: the zips hold resources/** and LICENSE.txt, the jar src/ only.
#
# Usage (from the repository root, after the Ant build): bash test/run-tests.sh <jar directory>
#   <jar directory>  the directory holding the IB Gateway jars ($IBC_BIN in CI)
set -euo pipefail

jars="${1:?usage: test/run-tests.sh <directory of the IB Gateway jars>}"
mkdir -p target/test-classes
mapfile -t sources < <(find test -name '*.java' | sort)
javac --release 17 -encoding UTF-8 -cp "target/classes:${jars}/*" -d target/test-classes "${sources[@]}"

status=0
while IFS= read -r source; do
  test_class="${source#test/}"
  test_class="${test_class%.java}"
  test_class="${test_class//\//.}"
  java -Djava.awt.headless=true -cp "target/classes:target/test-classes:${jars}/*" "${test_class}" || status=1
done < <(find test -name '*Test.java' | sort)
exit "${status}"

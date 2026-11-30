#!/usr/bin/env bash
# Local runner: clean test run -> Allure HTML report -> open it in the default browser.
# Extra arguments go to Maven, e.g. ./run-tests.sh -DbaseUrl=https://example.test
# Exit code is Maven's test exit code (non-zero when any test fails).
set -u
cd "$(dirname "$0")" || exit 1

REPORT="target/site/allure-maven-plugin/index.html"

# macOS: select JDK 21 for this script only. Elsewhere JAVA_HOME must already point to JDK 21.
if [ -x /usr/libexec/java_home ] && jdk21="$(/usr/libexec/java_home -v 21 2>/dev/null)"; then
    export JAVA_HOME="$jdk21"
fi

mvn -version || exit 1

# 'clean' removes target/allure-results, so the report only contains this run.
mvn -B clean test "$@"
test_status=$?

if mvn -B -q allure:report; then
    if [ "${CI:-false}" = "true" ]; then
        echo "CI detected: report generated at $REPORT (not opened)."
    elif command -v open >/dev/null 2>&1; then
        open "$REPORT"
    else
        echo "Report generated at $REPORT"
    fi
else
    echo "Allure report generation failed." >&2
    [ "$test_status" -eq 0 ] && test_status=1
fi

exit "$test_status"

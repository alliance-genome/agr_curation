#!/usr/bin/env bash
# Fails if two integration tests (IT_<number>_<Name>.java) use the same number.
set -euo pipefail

test_dir="${1:-src/test/java}"

tests=$(find "$test_dir" -name 'IT_[0-9]*.java' -exec basename {} \; | sort)
if [ -z "$tests" ]; then
	echo "No integration tests found in $test_dir"
	exit 1
fi

duplicates=$(echo "$tests" | sed -E 's/^(IT_[0-9]+).*/\1/' | uniq -d)
if [ -n "$duplicates" ]; then
	echo "Integration test numbers must be unique. These are used more than once:"
	for number in $duplicates; do
		echo "$tests" | grep -E "^${number}[^0-9]"
	done
	exit 1
fi

echo "All integration test numbers are unique."

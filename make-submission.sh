#!/usr/bin/env bash
# Builds the course submission: plain Java, no packages, no Maven, no libraries.
# Output: submission/IC2025001/ and submission/IC2025001.zip
set -euo pipefail
cd "$(dirname "$0")"

ROLL=IC2025001
OUT=submission/$ROLL
rm -rf submission
mkdir -p "$OUT/tests" "$OUT/docs"

# 1. Copy every source file into one folder, dropping package lines and project imports.
for f in $(find src/main/java -name '*.java'); do
  name=$(basename "$f")
  if [ -e "$OUT/$name" ]; then echo "duplicate class name: $name"; exit 1; fi
  sed -e '/^package /d' -e '/^import com\.lms\./d' -e 's/\r$//' "$f" > "$OUT/$name"
done

# 2. Test scripts and design documents.
cp src/test/resources/scripts/*.txt "$OUT/tests/"
cp docs/uml/class-diagram.pdf docs/design.md "$OUT/docs/"

cat > "$OUT/README.txt" <<'EOF'
Library Management System - Java capstone

Compile (plain JDK, no build tool, no libraries):
    javac *.java

Run:
    java Main < tests/sample-input.txt

Check against the expected output:
    java Main < tests/sample-input.txt > out.txt
    diff out.txt tests/sample-expected.txt        (Linux/macOS)
    fc out.txt tests\sample-expected.txt          (Windows)

tests/ holds NAME-input.txt / NAME-expected.txt pairs:
    sample                 the sample session from the problem statement
    error-*                one script per error in section 7
    limits                 a member of each type reaching their limit
    reports-empty          every report printing NONE
    reserve                the optional RESERVE bonus
    step8 / step9 / step10 scripts written while building each step

docs/class-diagram.pdf     UML class diagram
docs/design.md             where each rule lives and why
EOF

# 3. Compile with plain javac and run every script.
build=$(mktemp -d)
javac -d "$build" "$OUT"/*.java
status=0
for input in "$OUT"/tests/*-input.txt; do
  name=$(basename "$input" -input.txt)
  if java -cp "$build" Main < "$input" | diff -q - "$OUT/tests/$name-expected.txt" > /dev/null; then
    echo "PASS  $name"
  else
    echo "FAIL  $name"; status=1
  fi
done
rm -rf "$build"
[ $status -eq 0 ] || exit 1

# 4. Zip it.
(cd submission && python3 -c "import shutil; shutil.make_archive('$ROLL', 'zip', '.', '$ROLL')")
echo "Built submission/$ROLL.zip"

#!/usr/bin/env bash
# Regenerates src/test/resources/golden/<case>/ from the COBOL program for
# every src/test/resources/inputs/<case>.txt, plus the "missing-acctfile" case.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
RES="$HERE/../src/test/resources"
for input in "$RES"/inputs/*.txt "$RES/inputs/missing-acctfile.txt"; do
    name="$(basename "$input" .txt)"
    rm -rf "$RES/golden/$name"
    "$HERE/run-cobol.sh" "$input" "$RES/golden/$name"
    echo "generated golden/$name (rc=$(cat "$RES/golden/$name/RC"))"
done

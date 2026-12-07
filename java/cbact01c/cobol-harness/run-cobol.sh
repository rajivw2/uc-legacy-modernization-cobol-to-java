#!/usr/bin/env bash
# Compiles and runs the original CBACT01C under GnuCOBOL against an ASCII
# account extract, producing the reference outputs used by the Java tests.
#
# usage: run-cobol.sh <acctdata.txt> <output-dir>
# outputs: OUTFILE, ARRYFILE, VBRCFILE, SYSOUT (stdout), RC (exit code)
# If <acctdata.txt> does not exist, CBACT01C runs without an ACCTFILE
# (exercises the open-error / abend path).
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
REPO_APP="$(cd "$HERE/../../../app" && pwd)"
COBC_FLAGS=(-std=ibm -fsign=EBCDIC)

input="$(realpath -m "$1")"
out="$(mkdir -p "$2" && realpath "$2")"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

cobc -x "${COBC_FLAGS[@]}" -o "$work/LOADKSDS" "$HERE/LOADKSDS.cbl"
cobc -x "${COBC_FLAGS[@]}" -I "$REPO_APP/cpy" -o "$work/CBACT01C" \
    "$REPO_APP/cbl/CBACT01C.cbl" "$HERE/COBDATFT.cbl" "$HERE/CEE3ABD.cbl"

if [[ -f "$input" ]]; then
    INFILE="$input" ACCTFILE="$work/acctfile.dat" "$work/LOADKSDS"
fi

rm -f "$out"/{OUTFILE,ARRYFILE,VBRCFILE,SYSOUT,RC}
set +e
( cd "$work" && ACCTFILE="$work/acctfile.dat" OUTFILE="$out/OUTFILE" \
    ARRYFILE="$out/ARRYFILE" VBRCFILE="$out/VBRCFILE" \
    ./CBACT01C >"$out/SYSOUT" 2>"$work/stderr" )
echo $? >"$out/RC"
set -e
grep -v "implicit CLOSE" "$work/stderr" >&2 || true

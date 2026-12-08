---
name: cobol-to-java-migration
description: Port a CardDemo COBOL batch program (app/cbl/*.cbl) to a Java 17 Maven project whose output is proven byte-for-byte identical to the original via a GnuCOBOL harness and JUnit equivalence tests. Use when asked to migrate, rewrite, modernize or port a COBOL program to Java in uc-legacy-modernization-cobol-to-java.
---

# COBOL batch program -> Java 17 with proven equivalence

Reference implementation: `java/cbact01c/` (port of `app/cbl/CBACT01C.cbl`). Copy its layout, harness and test style; read its README first.

## Environment
- Needs `cobc` (apt `gnucobol3`), `mvn` and JDK 17. The repo blueprint installs them.
- Ubuntu Maven 3.6 defaults to Java 5: every new `pom.xml` must set `maven.compiler.release` 17.
- If Maven Central returns HTTP 429, switch `~/.m2/settings.xml` to the mirror `https://maven-central.storage-download.googleapis.com/maven2/`. Maven may have cached the error body as a POM (`Non-parseable POM`): delete only the artifact directories those errors name, plus `find ~/.m2/repository -name '*.lastUpdated' -delete`. Don't wipe the whole repository, which can hold locally installed artifacts.

## 1. Analyse before writing code
Read the full program plus every `COPY` member (`app/cpy`), any called routine (`app/asm`, `app/maclib`, other `app/cbl`), and the JCL in `app/jcl` that runs it (DD names, record formats, VSAM `KEYS(len offset)`). Write down:
- every file: organization, access mode, key, record length, fixed/variable;
- each record layout with byte offsets and PIC/usage (`DISPLAY` zoned with overpunch sign, `COMP-3`, `COMP`);
- control flow per paragraph, every `DISPLAY` (SYSOUT is output too), every file-status check and abend path (`CEE3ABD`, return codes);
- quirks: fields only moved on some branches (value carries over from the previous record), missing CLOSEs, `INITIALIZE` scope, negative zero, routines that only move bytes.
Report suspected bugs to the user; do not silently fix them in the port.

## 2. Make the original runnable under GnuCOBOL (`<port>/cobol-harness/`)
- Compile with `cobc -x -std=ibm -fsign=EBCDIC -I app/cpy`.
- Write COBOL stand-ins for anything that can't run off the mainframe, mirroring its exact behaviour: assembler routines (see `COBDATFT.cbl`) and LE services (`CEE3ABD.cbl` sets RETURN-CODE and stops).
- Indexed (KSDS) inputs: load the ASCII samples from `app/data/ASCII` into a GnuCOBOL indexed file with a small loader (`LOADKSDS.cbl`).
- `run-cobol.sh <input> <outdir>` writes every output file, `SYSOUT` and `RC`. `generate-golden.sh` regenerates `src/test/resources/golden/<case>/` for every `inputs/<case>.txt`.
- Map DD names to files through environment variables of the same name.

## 3. Java port (`java/<program>/`, package `com.carddemo.batch.<program>`)
- Copybooks become `record` types with `parse(...)` and `toBytes()`. Use sealed interfaces for `REDEFINES`/`OCCURS` variants.
- Money is `BigDecimal`. Keep codecs separate: `ZonedDecimal` (trailing overpunch; keep the sign separately so `-0` survives a MOVE), `PackedDecimal` (`COMP-3`).
- One job class ports the PROCEDURE DIVISION paragraph by paragraph and returns the COBOL return code. Map I/O exceptions to file statuses (missing 35, access denied 37, other 30) and print the same messages as the COBOL program.
- Write outputs in ISO-8859-1. Variable-length records under GnuCOBOL get a 4-byte length header.
- CLI: positional paths or DD-name env vars. Java 17 only: no pattern-matching `switch`.

## 4. Equivalence tests (JUnit 5)
- **Golden test:** run Java on each `inputs/<case>` and compare every output file, SYSOUT and RC byte-for-byte with `golden/<case>`.
- **Live test:** re-run the COBOL via `run-cobol.sh` and compare. Disable it with `@EnabledIf` when `cobc` is not on PATH.
- **Inputs:** the repo sample, an edge-case file (negative, zero, `-0`, plain trailing digits, non-zero optional fields, blank/odd dates, short line), an empty file and a missing file (abend path).
- **Unit tests:** codecs and any reproduced quirk.
- On a mismatch, diff with `cmp -l` / `xxd`. Typical cause: GnuCOBOL `DISPLAY` of a group normalizes signed fields that were touched.

## 5. Bugs in the original
Port faithfully first and get every test green. If the user wants bugs fixed, fix the COBOL and the Java together, regenerate the goldens, and list which golden files changed in the PR.

## Report
Business logic summary, record-layout table, quirks (reproduced or fixed), what "identical" means (GnuCOBOL, not z/OS: SYSOUT sign formatting and variable-record headers may differ on the mainframe), and the test count.

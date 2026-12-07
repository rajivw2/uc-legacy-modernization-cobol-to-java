# CBACT01C – Java 17 port

Java port of the CardDemo batch program [`app/cbl/CBACT01C.cbl`](../../app/cbl/CBACT01C.cbl),
plus a GnuCOBOL harness and JUnit tests that check the Java output is byte-for-byte identical
to the COBOL output.

## What CBACT01C does

It reads the account master (VSAM KSDS `ACCTFILE`, copybook `CVACT01Y`, 300 bytes) in key
order. For each account it prints the fields to SYSOUT and writes three extract files:

| DD | Record | Length | Content |
|---|---|---|---|
| `OUTFILE` | `OUT-ACCT-REC` | 107 fixed | Account fields. The reissue date is converted to `YYYYMMDD` by the assembler routine `COBDATFT` (copybook `CODATECN`). `OUT-ACCT-CURR-CYC-DEBIT` is `COMP-3` and is set to 2525.00 when the account's cycle debit is zero. |
| `ARRYFILE` | `ARR-ARRAY-REC` | 110 fixed | Account id plus `OCCURS 5` slots of (balance, `COMP-3` debit): (bal, 1005.00), (bal, 1525.00), (-1025.00, -2500.00), and two `INITIALIZE`d slots. |
| `VBRCFILE` | `VBRC-REC1` / `VBRC-REC2` | variable, 12 and 39 | (id, status) and (id, balance, credit limit, reissue year). |

If any file fails to open, read or write, the program prints the file status
(`9910-DISPLAY-IO-STATUS`) and abends with code 999 (`CEE3ABD`).

### Quirks kept in the Java port

* `OUT-ACCT-CURR-CYC-DEBIT` is only assigned when the account's debit is zero. Any other
  account keeps the value left in the record area by the previous record: 2525.00, or
  low-values (`00` bytes, not valid packed data) if it is the first record. This looks like a
  bug in the original program.
* `OUTFILE`, `ARRYFILE` and `VBRCFILE` are never explicitly closed.
* `COBDATFT` only moves bytes. A blank or badly formatted reissue date is passed through
  rearranged, and `OUT-ACCT-REISSUE-DATE` always ends with 2 spaces.

## Java design

| COBOL | Java |
|---|---|
| `CVACT01Y` | `model.AccountRecord` (record) |
| `OUT-ACCT-REC`, `ARR-ARRAY-REC`, `VBRC-REC1/2` | `model.AccountOutRecord`, `model.BalanceArrayRecord` (sealed slot types), `model.VariableRecords` |
| `PIC S9(10)V99` zoned / `COMP-3` | `codec.ZonedDecimal` (keeps negative zero), `codec.PackedDecimal` |
| `COBDATFT` (HLASM) | `codec.DateFormatConverter` |
| KSDS sequential read | `io.KsdsAccountFile`: reads the line-sequential extract (`app/data/ASCII/acctdata.txt` format) and sorts it by key. Duplicate keys are rejected. |
| `WRITE` / `FILE STATUS` | `io.RecordWriter`, `io.FileStatusException` (35 not found, 37 access denied, 30 other) |
| procedure division | `AccountExtractJob`. `Cbact01cApplication` is the CLI and exits with the return code. |

## Build and run

```bash
mvn package
java -jar target/cbact01c-1.0.0-SNAPSHOT.jar ACCTFILE OUTFILE ARRYFILE VBRCFILE
# or: ACCTFILE=... OUTFILE=... ARRYFILE=... VBRCFILE=... java -jar target/cbact01c-1.0.0-SNAPSHOT.jar
```

## Equivalence testing

`cobol-harness/run-cobol.sh <input> <dir>` builds the original program with GnuCOBOL 3
(`-std=ibm -fsign=EBCDIC`), loads the input into an indexed file, runs it, and saves
`OUTFILE`, `ARRYFILE`, `VBRCFILE`, `SYSOUT` and `RC`. Since the assembler and LE routines
can't run off the mainframe, the harness uses COBOL stand-ins: `COBDATFT.cbl` copies the
HLASM byte moves exactly, and `CEE3ABD.cbl` ends the run with the abend code as the return code.

* `GoldenCobolEquivalenceTest` compares Java with recorded COBOL output in
  `src/test/resources/golden/` (regenerate with `cobol-harness/generate-golden.sh`).
* `LiveCobolEquivalenceTest` runs the COBOL program fresh for each input and compares.
  It is skipped when `cobc` is not installed.

Sample inputs (`src/test/resources/inputs/`): the repo's 50-account `acctdata.txt`,
`edge-cases.txt` (records out of key order, negative values and negative zero, maximum values,
non-zero cycle debits, blank or odd reissue dates, a short line), an empty file, and a missing
file (abend path).

Behaviour that comes from GnuCOBOL rather than z/OS, and that the Java port copies:
`DISPLAY` of a signed field prints digits followed by `+`/`-`; GnuCOBOL rewrites a
plain trailing digit into overpunch form once the field has been used, so
`DISPLAY ACCOUNT-RECORD` shows it normalized; and variable-length records use a 4-byte
header with a 2-byte big-endian data length (a z/OS RDW counts the header in its length).

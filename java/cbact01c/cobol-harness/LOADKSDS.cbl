      *****************************************************************
      * Loads a line-sequential ASCII account extract (CVACT01Y,
      * 300 bytes) into a GnuCOBOL indexed file that stands in for
      * the ACCTDATA VSAM KSDS read by CBACT01C.
      *****************************************************************
       IDENTIFICATION DIVISION.
       PROGRAM-ID. LOADKSDS.
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT IN-FILE ASSIGN TO INFILE
                  ORGANIZATION IS LINE SEQUENTIAL.
           SELECT KSDS-FILE ASSIGN TO ACCTFILE
                  ORGANIZATION IS INDEXED
                  ACCESS MODE IS RANDOM
                  RECORD KEY IS KSDS-KEY
                  FILE STATUS IS WS-STAT.
       DATA DIVISION.
       FILE SECTION.
       FD  IN-FILE.
       01  IN-REC                PIC X(300).
       FD  KSDS-FILE.
       01  KSDS-REC.
           05  KSDS-KEY          PIC 9(11).
           05  KSDS-DATA         PIC X(289).
       WORKING-STORAGE SECTION.
       01  WS-STAT               PIC XX.
       01  WS-EOF                PIC X VALUE 'N'.
       PROCEDURE DIVISION.
           OPEN INPUT IN-FILE OUTPUT KSDS-FILE
           PERFORM UNTIL WS-EOF = 'Y'
              READ IN-FILE
                 AT END MOVE 'Y' TO WS-EOF
                 NOT AT END
                    WRITE KSDS-REC FROM IN-REC
                    IF WS-STAT NOT = '00'
                       DISPLAY 'LOADKSDS WRITE STATUS ' WS-STAT
                               UPON SYSERR
                       MOVE 8 TO RETURN-CODE
                    END-IF
              END-READ
           END-PERFORM
           CLOSE IN-FILE KSDS-FILE
           GOBACK.

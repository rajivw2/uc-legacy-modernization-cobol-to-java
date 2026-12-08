      *****************************************************************
      * GnuCOBOL stand-in for the HLASM routine app/asm/COBDATFT.asm.
      * Mirrors the assembler byte moves exactly so that CBACT01C can
      * be run off-mainframe as the reference for the Java port.
      *****************************************************************
       IDENTIFICATION DIVISION.
       PROGRAM-ID. COBDATFT.
       DATA DIVISION.
       LINKAGE SECTION.
       01  CO-REC.
           05  CO-IN-TYPE        PIC X.
           05  CO-IN-DATE        PIC X(20).
           05  CO-OUT-TYPE       PIC X.
           05  CO-OUT-DATE       PIC X(20).
           05  CO-ERR-MSG        PIC X(38).
       PROCEDURE DIVISION USING CO-REC.
           EVALUATE TRUE
             WHEN CO-IN-TYPE = '1'
               IF CO-IN-DATE(5:1) = '-' OR CO-OUT-TYPE = '2'
                  MOVE 'INVALID INPUT' TO CO-ERR-MSG
               ELSE
                  MOVE CO-IN-DATE(1:4) TO CO-OUT-DATE(1:4)
                  MOVE '-'             TO CO-OUT-DATE(5:1)
                  MOVE CO-IN-DATE(5:2) TO CO-OUT-DATE(6:2)
                  MOVE '-'             TO CO-OUT-DATE(8:1)
                  MOVE CO-IN-DATE(7:2) TO CO-OUT-DATE(9:2)
               END-IF
             WHEN CO-IN-TYPE = '2'
               IF CO-OUT-TYPE = '1'
                  MOVE 'INVALID INPUT' TO CO-ERR-MSG
               ELSE
                  MOVE CO-IN-DATE(1:4)  TO CO-OUT-DATE(1:4)
                  MOVE CO-IN-DATE(6:2)  TO CO-OUT-DATE(5:2)
                  MOVE CO-IN-DATE(9:2)  TO CO-OUT-DATE(7:2)
               END-IF
             WHEN OTHER
               MOVE 'INVALID INPUT' TO CO-ERR-MSG
           END-EVALUATE
           GOBACK.

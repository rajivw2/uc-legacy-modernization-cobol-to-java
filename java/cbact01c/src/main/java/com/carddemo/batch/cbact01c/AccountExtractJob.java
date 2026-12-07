package com.carddemo.batch.cbact01c;

import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_DIGITS;
import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_SCALE;

import com.carddemo.batch.cbact01c.codec.DateFormatConverter;
import com.carddemo.batch.cbact01c.codec.DateFormatConverter.DateLayout;
import com.carddemo.batch.cbact01c.codec.PackedDecimal;
import com.carddemo.batch.cbact01c.codec.ZonedDecimal;
import com.carddemo.batch.cbact01c.io.FileStatusException;
import com.carddemo.batch.cbact01c.io.KsdsAccountFile;
import com.carddemo.batch.cbact01c.io.RecordWriter;
import com.carddemo.batch.cbact01c.io.Sysout;
import com.carddemo.batch.cbact01c.model.AccountOutRecord;
import com.carddemo.batch.cbact01c.model.AccountRecord;
import com.carddemo.batch.cbact01c.model.BalanceArrayRecord;
import com.carddemo.batch.cbact01c.model.BalanceArrayRecord.BalanceSlot;
import com.carddemo.batch.cbact01c.model.BalanceArrayRecord.Initialized;
import com.carddemo.batch.cbact01c.model.BalanceArrayRecord.Populated;
import com.carddemo.batch.cbact01c.model.VariableRecords.BalanceRecord;
import com.carddemo.batch.cbact01c.model.VariableRecords.StatusRecord;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Java port of the CardDemo batch program {@code CBACT01C}: reads every account in key order
 * and writes it to three extract files while echoing it to SYSOUT.
 *
 * <ul>
 *   <li>OUTFILE: {@link AccountOutRecord}, reissue date reformatted to YYYYMMDD,
 *       cycle debit defaulted to 2525.00 when the account has none</li>
 *   <li>ARRYFILE: {@link BalanceArrayRecord} with three fixed-pattern balance slots</li>
 *   <li>VBRCFILE: a 12-byte {@link StatusRecord} and a 39-byte {@link BalanceRecord}</li>
 * </ul>
 *
 * <p>Output is byte-for-byte what the COBOL program produces under GnuCOBOL
 * ({@code -std=ibm -fsign=EBCDIC}), including two quirks of the original:
 * the cycle debit in OUTFILE is only assigned when the account's debit is zero, so other
 * accounts inherit the previous record's value (low-values for the first record), and
 * OUTFILE/ARRYFILE/VBRCFILE are never explicitly closed (harmless here).
 */
public final class AccountExtractJob {

    public static final int RC_OK = 0;
    public static final int RC_ABEND = 999;

    static final BigDecimal DEFAULT_CYCLE_DEBIT = new BigDecimal("2525.00");
    private static final int REISSUE_DATE_LENGTH = 10;

    private final JobFiles files;
    private final Sysout sysout;

    /** Last value of OUT-ACCT-CURR-CYC-DEBIT; the FD record area starts as low-values. */
    private byte[] outCycleDebit = new byte[PackedDecimal.length(AMOUNT_DIGITS)];

    public AccountExtractJob(JobFiles files, Sysout sysout) {
        this.files = files;
        this.sysout = sysout;
    }

    /** Runs the job and returns the program return code ({@link #RC_OK} or {@link #RC_ABEND}). */
    public int run() {
        sysout.display("START OF EXECUTION OF PROGRAM CBACT01C");
        try {
            process();
        } catch (Abend abend) {
            sysout.display("ABENDING PROGRAM");
            sysout.flush();
            return RC_ABEND;
        }
        sysout.display("END OF EXECUTION OF PROGRAM CBACT01C");
        sysout.flush();
        return RC_OK;
    }

    private void process() throws Abend {
        List<AccountRecord> accounts = openAccountFile();
        try (RecordWriter outFile = openOutput(files.outFile(), "ERROR OPENING OUTFILE");
             RecordWriter arrayFile = openOutput(files.arrayFile(), "ERROR OPENING ARRAYFILE");
             RecordWriter vbrcFile = openOutput(files.vbrcFile(), "ERROR OPENING VBRC FILE")) {
            for (AccountRecord account : accounts) {
                displayAccount(account);
                write(outFile, toOutRecord(account).toBytes(), false);
                write(arrayFile, toArrayRecord(account).toBytes(), false);

                var status = new StatusRecord(account.id(), account.activeStatus());
                var balance = new BalanceRecord(account.id(), account.currentBalance(),
                        account.creditLimit(), account.reissueDate().substring(0, 4));
                sysout.display("VBRC-REC1:", status.text());
                sysout.display("VBRC-REC2:", balance.text());
                write(vbrcFile, bytes(status.text()), true);
                write(vbrcFile, bytes(balance.text()), true);

                sysout.display(account.imageWithNormalizedSigns());
            }
        } catch (FileStatusException e) {
            sysout.display("ACCOUNT FILE WRITE STATUS IS:", e.fileStatus());
            throw abendWith(e.fileStatus());
        }
    }

    AccountOutRecord toOutRecord(AccountRecord account) {
        String reissue = DateFormatConverter.convert(
                account.reissueDate(), DateLayout.YYYY_MM_DD, DateLayout.YYYYMMDD);
        if (account.currentCycleDebit().isZero()) {
            outCycleDebit = PackedDecimal.encode(DEFAULT_CYCLE_DEBIT, AMOUNT_DIGITS, AMOUNT_SCALE);
        }
        return new AccountOutRecord(
                account.id(),
                account.activeStatus(),
                account.currentBalance(),
                account.creditLimit(),
                account.cashCreditLimit(),
                account.openDate(),
                account.expirationDate(),
                padRight(reissue, REISSUE_DATE_LENGTH),
                account.currentCycleCredit(),
                outCycleDebit,
                account.groupId());
    }

    static BalanceArrayRecord toArrayRecord(AccountRecord account) {
        ZonedDecimal balance = account.currentBalance();
        List<BalanceSlot> slots = List.of(
                new Populated(balance, new BigDecimal("1005.00")),
                new Populated(balance, new BigDecimal("1525.00")),
                new Populated(ZonedDecimal.of("-1025.00"), new BigDecimal("-2500.00")),
                new Initialized(),
                new Initialized());
        return new BalanceArrayRecord(account.id(), slots);
    }

    private void displayAccount(AccountRecord a) {
        sysout.display("ACCT-ID                 :", String.format("%011d", a.id()));
        sysout.display("ACCT-ACTIVE-STATUS      :", String.valueOf(a.activeStatus()));
        sysout.display("ACCT-CURR-BAL           :", amount(a.currentBalance()));
        sysout.display("ACCT-CREDIT-LIMIT       :", amount(a.creditLimit()));
        sysout.display("ACCT-CASH-CREDIT-LIMIT  :", amount(a.cashCreditLimit()));
        sysout.display("ACCT-OPEN-DATE          :", a.openDate());
        sysout.display("ACCT-EXPIRAION-DATE     :", a.expirationDate());
        sysout.display("ACCT-REISSUE-DATE       :", a.reissueDate());
        sysout.display("ACCT-CURR-CYC-CREDIT    :", amount(a.currentCycleCredit()));
        sysout.display("ACCT-CURR-CYC-DEBIT     :", amount(a.currentCycleDebit()));
        sysout.display("ACCT-GROUP-ID           :", a.groupId());
        sysout.display("-------------------------------------------------");
    }

    private List<AccountRecord> openAccountFile() throws Abend {
        try {
            return KsdsAccountFile.readInKeyOrder(files.accountFile());
        } catch (FileStatusException e) {
            sysout.display("ERROR OPENING ACCTFILE");
            throw abendWith(e.fileStatus());
        }
    }

    private RecordWriter openOutput(java.nio.file.Path path, String message) throws Abend {
        try {
            return RecordWriter.open(path);
        } catch (FileStatusException e) {
            sysout.display(message, e.fileStatus());
            throw abendWith(e.fileStatus());
        }
    }

    private static void write(RecordWriter writer, byte[] record, boolean variable) throws FileStatusException {
        if (variable) {
            writer.writeVariable(record);
        } else {
            writer.writeFixed(record);
        }
    }

    private Abend abendWith(String fileStatus) {
        sysout.display("FILE STATUS IS: NNNN", formatIoStatus(fileStatus));
        return new Abend();
    }

    /** Port of paragraph {@code 9910-DISPLAY-IO-STATUS}. */
    static String formatIoStatus(String status) {
        char stat1 = status.charAt(0);
        char stat2 = status.charAt(1);
        boolean numeric = Character.isDigit(stat1) && Character.isDigit(stat2);
        if (!numeric || stat1 == '9') {
            return stat1 + String.format("%03d", stat2 & 0xFF);
        }
        return "00" + status;
    }

    private static String padRight(String s, int length) {
        return s.length() >= length ? s.substring(0, length) : s + " ".repeat(length - s.length());
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Signals the equivalent of {@code 9999-ABEND-PROGRAM}. */
    private static final class Abend extends Exception {
        Abend() {
            super(null, null, false, false);
        }
    }

    private static String amount(ZonedDecimal value) {
        return value.toDisplay(AMOUNT_DIGITS, AMOUNT_SCALE);
    }
}

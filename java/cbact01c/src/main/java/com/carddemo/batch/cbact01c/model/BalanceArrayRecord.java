package com.carddemo.batch.cbact01c.model;

import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_DIGITS;
import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_SCALE;
import static com.carddemo.batch.cbact01c.model.AccountRecord.ID_DIGITS;

import com.carddemo.batch.cbact01c.codec.PackedDecimal;
import com.carddemo.batch.cbact01c.codec.ZonedDecimal;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** {@code ARR-ARRAY-REC} written to ARRYFILE (fixed 110 bytes, {@code ARR-ACCT-BAL OCCURS 5}). */
public record BalanceArrayRecord(long id, List<BalanceSlot> slots) {

    public static final int LENGTH = 110;
    public static final int OCCURS = 5;
    private static final String FILLER = "    ";

    /** One {@code ARR-ACCT-BAL} occurrence. */
    public sealed interface BalanceSlot permits Populated, Initialized {
    }

    /** An occurrence filled by {@code MOVE}s. */
    public record Populated(ZonedDecimal currentBalance, BigDecimal currentCycleDebit) implements BalanceSlot {
    }

    /** An occurrence left as {@code INITIALIZE} set it (unsigned-looking zeros). */
    public record Initialized() implements BalanceSlot {
    }

    public BalanceArrayRecord {
        if (slots.size() != OCCURS) {
            throw new IllegalArgumentException("expected " + OCCURS + " slots, got " + slots.size());
        }
        slots = List.copyOf(slots);
    }

    public byte[] toBytes() {
        var out = new ByteArrayOutputStream(LENGTH);
        out.writeBytes(text(Text.unsigned(id, ID_DIGITS)));
        for (BalanceSlot slot : slots) {
            if (slot instanceof Populated populated) {
                out.writeBytes(text(populated.currentBalance().toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)));
                out.writeBytes(PackedDecimal.encode(populated.currentCycleDebit(), AMOUNT_DIGITS, AMOUNT_SCALE));
            } else {
                out.writeBytes(text("0".repeat(AMOUNT_DIGITS)));
                out.writeBytes(PackedDecimal.encode(BigDecimal.ZERO, AMOUNT_DIGITS, AMOUNT_SCALE));
            }
        }
        out.writeBytes(text(FILLER));
        return out.toByteArray();
    }

    private static byte[] text(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }
}

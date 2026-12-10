package sped.compare.search;

import org.junit.jupiter.api.Test;
import sped.compare.domain.InvoiceItem;
import sped.compare.domain.Invoice;
import sped.compare.domain.Operation;
import sped.compare.domain.Participant;
import sped.compare.domain.AnalyticalSummary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceFilterTest {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final Invoice invoice = new Invoice("C100", Operation.INBOUND, false,
            new Participant("F1", "Padaria São João", "99888777000166", "", "", ""),
            "55", "00", "001", "1234", "4126", LocalDate.of(2026, 9, 1), null,
            new BigDecimal("1234.56"), ZERO, new BigDecimal("148.15"),
            List.of(new InvoiceItem("1", "P1", "Farinha de trigo", ZERO, "KG", ZERO, ZERO, "000", "1102", ZERO, ZERO, ZERO)),
            List.of(new AnalyticalSummary("000", "1102", ZERO, ZERO, ZERO, ZERO)),
            List.of(), List.of(), List.of());

    private boolean search(String term) {
        return InvoiceFilter.matching(term).test(invoice);
    }

    @Test
    void blankTermAcceptsAll() {
        assertTrue(search(""));
        assertTrue(search(null));
    }

    @Test
    void findsByCfop() {
        assertTrue(search("1102"));
        assertTrue(search("110"));
        assertFalse(search("5101"));
    }

    @Test
    void findsByAmountInSeveralFormats() {
        assertTrue(search("1.234,56"));
        assertTrue(search("1234,56"));
        assertTrue(search("1234.56"));
        assertTrue(search("148,15"));
        assertFalse(search("999,99"));
    }

    @Test
    void findsByDescriptionIgnoringAccentsAndCase() {
        assertTrue(search("sao joao"));
        assertTrue(search("FARINHA"));
        assertFalse(search("açúcar"));
    }
}

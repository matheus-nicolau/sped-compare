package sped.compare.parser;

import org.junit.jupiter.api.Test;
import sped.compare.domain.ReportInvoice;
import sped.compare.domain.Operation;
import sped.compare.domain.ReportFile;
import sped.compare.parser.xls.Sheet;
import sped.compare.parser.xls.XlsReportParser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XlsReportParserTest {

    private static final double SEPTEMBER_2026 = 46266.0;
    private static final double AUGUST_2026 = 46235.0;

    private final XlsReportParser parser = new XlsReportParser();
    private final List<Sheet.Row> rows = new ArrayList<>();

    private void row(Object... columnValue) {
        Map<Integer, Object> cells = new HashMap<>();
        for (int i = 0; i < columnValue.length; i += 2) {
            cells.put((Integer) columnValue[i], columnValue[i + 1]);
        }
        rows.add(new Sheet.Row(rows.size(), cells));
    }

    private void header() {
        row(0, "Código", 2, "Data", 4, "Nota", 6, "Série", 8, "Espécie", 12, "Cliente",
                13, "CFOP", 20, "Valor Contábil", 24, "Tipo", 25, "Base Cálculo", 27, "Alíq.", 28, "Valor");
    }

    private void invoice(double code, double date, String number, String series, double cfop,
                      double accountingValue, String type, double amount) {
        row(0, code, 2, date, 4, number, 6, series, 8, 36.0, 12, "CLIENTE", 13, cfop,
                20, accountingValue, 24, type, 25, 0.0, 27, 0.0, 28, amount);
    }

    private ReportFile interpret() {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 30);
        return parser.interpret(new Sheet(rows), Operation.OUTBOUND,
                d -> d != null && !d.isBefore(start) && !d.isAfter(end));
    }

    @Test
    void groupsRowsOfSameInvoiceAndSumsAmounts() {
        row(0, "ACOMPANHAMENTO DE SAÍDAS");
        header();
        invoice(1, SEPTEMBER_2026, "100", "1", 5101, 1000.0, "ICMS    ", 120.0);
        invoice(2, SEPTEMBER_2026, "100", "1", 5405, 200.0, "ICMS    ", 0.0);
        row(24, "SUBTRI", 28, 30.0);
        row(0, "Total Dia");
        row(20, 1200.0, 24, "ICMS    ", 28, 120.0);

        ReportFile report = interpret();

        assertEquals(1, report.invoices().size());
        ReportInvoice invoice = report.invoices().getFirst();
        assertEquals(Set.of("5101", "5405"), invoice.cfops());
        assertEquals(new BigDecimal("1200.00"), invoice.accountingValue());
        assertEquals(new BigDecimal("120.00"), invoice.icmsAmount());
        assertEquals(3, invoice.taxes().size());
    }

    @Test
    void ignoresRepeatedHeaderAndDropsOutOfPeriod() {
        header();
        invoice(1, AUGUST_2026, "99", "1", 5101, 50.0, "ICMS", 0.0);
        invoice(2, SEPTEMBER_2026, "100", "1", 5101, 10.0, "ICMS", 0.0);
        header();
        invoice(3, SEPTEMBER_2026, "101", "1", 5101, 20.0, "ICMS", 0.0);

        ReportFile report = interpret();

        assertEquals(List.of("100", "101"), report.invoices().stream().map(ReportInvoice::number).toList());
        assertEquals(1, report.invoicesOutOfPeriod());
    }

    @Test
    void requiresHeader() {
        row(0, "planilha qualquer");
        assertThrows(IllegalArgumentException.class, this::interpret);
    }
}

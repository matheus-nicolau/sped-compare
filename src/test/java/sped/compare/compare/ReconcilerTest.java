package sped.compare.compare;

import org.junit.jupiter.api.Test;
import sped.compare.domain.ReportRow;
import sped.compare.domain.Invoice;
import sped.compare.domain.ReportInvoice;
import sped.compare.domain.Operation;
import sped.compare.domain.Participant;
import sped.compare.domain.ReportFile;
import sped.compare.domain.AnalyticalSummary;
import sped.compare.domain.SpedFile;
import sped.compare.domain.ReportTax;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReconcilerTest {

    private static final LocalDate DATE = LocalDate.of(2026, 9, 10);
    private static final Participant SUPPLIER =
            new Participant("F1", "FORNECEDOR", "99888777000166", "", "", "");

    private static Invoice spedInvoice(Operation operation, String number, String situationCode,
                                       String cfop, String amount, String icms) {
        return new Invoice("C100", operation, operation == Operation.OUTBOUND,
                operation == Operation.INBOUND ? SUPPLIER : null, "55", situationCode, "001", number, "",
                DATE, DATE, new BigDecimal(amount), BigDecimal.ZERO, new BigDecimal(icms), List.of(),
                cfop.isEmpty() ? List.of() : List.of(new AnalyticalSummary("000", cfop, BigDecimal.ZERO,
                        new BigDecimal(amount), BigDecimal.ZERO, new BigDecimal(icms))),
                List.of(), List.of(), List.of());
    }

    private static ReportInvoice reportInvoice(Operation operation, String number, String document,
                                               String cfop, String amount, String icms) {
        ReportInvoice invoice = new ReportInvoice(operation, number, "1", "36", "X", document, DATE);
        invoice.addRow(new ReportRow(1, cfop, new BigDecimal(amount)));
        invoice.addTax(new ReportTax("ICMS", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal(icms)));
        return invoice;
    }

    private static SpedFile sped(Invoice... invoices) {
        return new SpedFile("E", "", "", "PR", DATE.withDayOfMonth(1), DATE.withDayOfMonth(30),
                List.of(invoices), Map.of(), Map.of());
    }

    @Test
    void matchesByNumberSeriesAndDocumentAndClassifies() {
        SpedFile sped = sped(
                spedInvoice(Operation.INBOUND, "0010", "00", "1102", "100.00", "12.00"),
                spedInvoice(Operation.OUTBOUND, "20", "00", "5101", "50.00", "0"),
                spedInvoice(Operation.OUTBOUND, "21", "02", "", "0", "0"),
                spedInvoice(Operation.OUTBOUND, "22", "00", "5101", "70.00", "0"));
        ReportFile inbound = new ReportFile(Operation.INBOUND, List.of(
                reportInvoice(Operation.INBOUND, "10", "99.888.777/0001-66", "1102", "100.004", "11.00"),
                reportInvoice(Operation.INBOUND, "11", "11111111000111", "1933", "500", "0")), 0);
        ReportFile outbound = new ReportFile(Operation.OUTBOUND, List.of(
                reportInvoice(Operation.OUTBOUND, "20", "", "6101", "50", "0"),
                reportInvoice(Operation.OUTBOUND, "21", "", "5101", "0", "0")), 0);

        List<InvoicePair> pairs = new Reconciler().reconcile(sped, inbound, outbound);
        Map<String, InvoicePair> byNumber = new HashMap<>();
        pairs.forEach(p -> byNumber.put(p.operation() + (p.hasSped() ? p.sped().number() : p.report().number()), p));

        assertEquals(5, pairs.size());

        InvoicePair inboundPair = byNumber.get("INBOUND0010");
        assertEquals(ComparisonStatus.OK, new TotalAmountComparison().status(inboundPair));
        assertEquals(ComparisonStatus.MISMATCH, new IcmsComparison().status(inboundPair));
        assertEquals(ComparisonStatus.OK, new CfopComparison().status(inboundPair));

        assertEquals(ComparisonStatus.MISSING, new MissingInvoicesComparison().status(byNumber.get("INBOUND11")));
        assertEquals(ComparisonStatus.MISMATCH, new CfopComparison().status(byNumber.get("OUTBOUND20")));
        assertEquals(ComparisonStatus.CANCELLED, new CfopComparison().status(byNumber.get("OUTBOUND21")));
        assertEquals(ComparisonStatus.MISSING, new MissingInvoicesComparison().status(byNumber.get("OUTBOUND22")));
    }

    @Test
    void comparesOnlyOperationsWithReport() {
        SpedFile sped = sped(
                spedInvoice(Operation.INBOUND, "10", "00", "1102", "100.00", "12.00"),
                spedInvoice(Operation.OUTBOUND, "20", "00", "5101", "50.00", "0"));
        ReportFile outbound = new ReportFile(Operation.OUTBOUND, List.of(
                reportInvoice(Operation.OUTBOUND, "20", "", "5101", "50", "0")), 0);

        List<InvoicePair> pairs = new Reconciler().reconcile(sped, outbound);

        assertEquals(1, pairs.size());
        assertEquals(Operation.OUTBOUND, pairs.getFirst().operation());
        assertEquals(ComparisonStatus.OK, new MissingInvoicesComparison().status(pairs.getFirst()));
    }
}

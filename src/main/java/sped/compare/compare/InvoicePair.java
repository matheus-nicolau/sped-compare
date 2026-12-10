package sped.compare.compare;

import sped.compare.domain.Invoice;
import sped.compare.domain.ReportInvoice;
import sped.compare.domain.Operation;

public record InvoicePair(Operation operation, Invoice sped, ReportInvoice report) {

    public boolean hasSped() {
        return sped != null;
    }

    public boolean hasReport() {
        return report != null;
    }

    public boolean complete() {
        return hasSped() && hasReport();
    }

    public boolean cancelled() {
        return hasSped() && sped.cancelled();
    }

    public String sortKey() {
        String number = hasSped() ? sped.number() : report.number();
        return "%020d".formatted(safeParseLong(number));
    }

    private static long safeParseLong(String number) {
        try {
            return Long.parseLong(number.replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

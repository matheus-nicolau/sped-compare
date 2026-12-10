package sped.compare.compare;

import sped.compare.domain.Invoice;
import sped.compare.domain.ReportInvoice;
import sped.compare.domain.Operation;
import sped.compare.util.TextUtils;

public record InvoiceKey(Operation operation, String number, String series, String document) {

    public static InvoiceKey of(Invoice invoice) {
        String document = invoice.operation() == Operation.INBOUND ? TextUtils.digits(invoice.participantDocument()) : "";
        return new InvoiceKey(invoice.operation(), TextUtils.stripLeadingZeros(invoice.number()),
                TextUtils.stripLeadingZeros(invoice.series()), document);
    }

    public static InvoiceKey of(ReportInvoice invoice) {
        String document = invoice.operation() == Operation.INBOUND ? TextUtils.digits(invoice.document()) : "";
        return new InvoiceKey(invoice.operation(), TextUtils.stripLeadingZeros(invoice.number()),
                TextUtils.stripLeadingZeros(invoice.series()), document);
    }

    public InvoiceKey withoutDocument() {
        return new InvoiceKey(operation, number, series, "");
    }
}

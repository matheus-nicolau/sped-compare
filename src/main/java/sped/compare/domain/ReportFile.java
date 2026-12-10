package sped.compare.domain;

import java.util.List;

public record ReportFile(Operation operation, List<ReportInvoice> invoices, int invoicesOutOfPeriod) {
}

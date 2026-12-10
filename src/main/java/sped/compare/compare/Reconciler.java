package sped.compare.compare;

import sped.compare.domain.Invoice;
import sped.compare.domain.Operation;
import sped.compare.domain.ReportInvoice;
import sped.compare.domain.ReportFile;
import sped.compare.domain.SpedFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Reconciler {

    public List<InvoicePair> reconcile(SpedFile sped, ReportFile... reports) {
        return reconcile(sped, Arrays.asList(reports));
    }

    public List<InvoicePair> reconcile(SpedFile sped, List<ReportFile> reports) {
        Set<Operation> reportedOperations = EnumSet.noneOf(Operation.class);
        Map<InvoiceKey, ReportInvoice> unmatched = new LinkedHashMap<>();
        for (ReportFile report : reports) {
            reportedOperations.add(report.operation());
            report.invoices().forEach(n -> unmatched.putIfAbsent(InvoiceKey.of(n), n));
        }

        List<InvoicePair> pairs = new ArrayList<>();
        List<Invoice> unpaired = new ArrayList<>();
        List<Invoice> comparableInvoices = sped.invoices().stream()
                .filter(invoice -> reportedOperations.contains(invoice.operation()))
                .toList();
        for (Invoice invoice : comparableInvoices) {
            ReportInvoice pair = unmatched.remove(InvoiceKey.of(invoice));
            if (pair != null) {
                pairs.add(new InvoicePair(invoice.operation(), invoice, pair));
            } else {
                unpaired.add(invoice);
            }
        }

        Map<InvoiceKey, List<InvoiceKey>> unmatchedWithoutDocument = new HashMap<>();
        unmatched.keySet().forEach(k -> unmatchedWithoutDocument.computeIfAbsent(k.withoutDocument(), x -> new ArrayList<>()).add(k));
        for (Invoice invoice : unpaired) {
            List<InvoiceKey> candidates = unmatchedWithoutDocument.getOrDefault(InvoiceKey.of(invoice).withoutDocument(), List.of());
            if (candidates.size() == 1) {
                pairs.add(new InvoicePair(invoice.operation(), invoice, unmatched.remove(candidates.getFirst())));
                candidates.clear();
            } else {
                pairs.add(new InvoicePair(invoice.operation(), invoice, null));
            }
        }

        unmatched.values().forEach(n -> pairs.add(new InvoicePair(n.operation(), null, n)));
        pairs.sort(Comparator.comparing(InvoicePair::operation).thenComparing(InvoicePair::sortKey));
        return List.copyOf(pairs);
    }
}

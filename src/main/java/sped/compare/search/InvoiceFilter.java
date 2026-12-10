package sped.compare.search;

import sped.compare.domain.InvoiceItem;
import sped.compare.domain.Invoice;
import sped.compare.util.Numbers;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

public final class InvoiceFilter {

    private InvoiceFilter() {
    }

    public static Predicate<Invoice> matching(String term) {
        if (term == null || term.isBlank()) {
            return invoice -> true;
        }
        String text = normalize(term);
        BigDecimal amount = Numbers.fromSearch(term);
        return invoice -> matchesText(invoice, text) || matchesAmount(invoice, amount);
    }

    private static boolean matchesText(Invoice invoice, String text) {
        return invoice.number().contains(text)
                || invoice.cfops().stream().anyMatch(cfop -> cfop.startsWith(text))
                || normalize(invoice.participantName()).contains(text)
                || invoice.participantDocument().contains(text)
                || invoice.key().contains(text)
                || invoice.items().stream().map(InvoiceItem::description).anyMatch(d -> normalize(d).contains(text))
                || invoice.additionalInfo().stream().anyMatch(i -> normalize(i).contains(text))
                || invoice.observations().stream().anyMatch(o -> normalize(o).contains(text));
    }

    private static boolean matchesAmount(Invoice invoice, BigDecimal amount) {
        return amount != null
                && (Numbers.equal(invoice.documentAmount(), amount) || Numbers.equal(invoice.icmsAmount(), amount));
    }

    private static String normalize(String text) {
        String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutAccents.toLowerCase(Locale.ROOT).trim();
    }
}

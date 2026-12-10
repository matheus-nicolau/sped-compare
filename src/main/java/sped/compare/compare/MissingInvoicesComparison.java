package sped.compare.compare;

public final class MissingInvoicesComparison implements Comparison {

    private static final String PRESENT = "Presente";
    private static final String MISSING = "Ausente";

    @Override
    public String title() {
        return "Notas Ausentes";
    }

    @Override
    public String spedValue(InvoicePair pair) {
        return pair.hasSped() ? PRESENT : MISSING;
    }

    @Override
    public String reportValue(InvoicePair pair) {
        return pair.hasReport() ? PRESENT : MISSING;
    }

    @Override
    public boolean matches(InvoicePair pair) {
        return true;
    }
}

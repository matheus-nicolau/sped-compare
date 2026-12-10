package sped.compare.compare;

import sped.compare.util.Numbers;

public final class TotalAmountComparison implements Comparison {

    @Override
    public String title() {
        return "Valor TOTAL";
    }

    @Override
    public String spedValue(InvoicePair pair) {
        return pair.hasSped() ? Numbers.format(pair.sped().documentAmount()) : "";
    }

    @Override
    public String reportValue(InvoicePair pair) {
        return pair.hasReport() ? Numbers.format(pair.report().accountingValue()) : "";
    }

    @Override
    public boolean matches(InvoicePair pair) {
        return Numbers.equal(pair.sped().documentAmount(), pair.report().accountingValue());
    }
}

package sped.compare.compare;

import sped.compare.util.Numbers;

public final class IcmsComparison implements Comparison {

    @Override
    public String title() {
        return "Valor ICMS";
    }

    @Override
    public String spedValue(InvoicePair pair) {
        return pair.hasSped() ? Numbers.format(pair.sped().icmsAmount()) : "";
    }

    @Override
    public String reportValue(InvoicePair pair) {
        return pair.hasReport() ? Numbers.format(pair.report().icmsAmount()) : "";
    }

    @Override
    public boolean matches(InvoicePair pair) {
        return Numbers.equal(pair.sped().icmsAmount(), pair.report().icmsAmount());
    }
}

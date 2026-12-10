package sped.compare.compare;

public final class CfopComparison implements Comparison {

    @Override
    public String title() {
        return "CFOP";
    }

    @Override
    public String spedValue(InvoicePair pair) {
        return pair.hasSped() ? pair.sped().cfopsText() : "";
    }

    @Override
    public String reportValue(InvoicePair pair) {
        return pair.hasReport() ? pair.report().cfopsText() : "";
    }

    @Override
    public boolean matches(InvoicePair pair) {
        return pair.sped().cfops().equals(pair.report().cfops());
    }
}

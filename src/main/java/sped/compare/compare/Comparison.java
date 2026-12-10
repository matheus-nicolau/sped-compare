package sped.compare.compare;

public interface Comparison {

    String title();

    String spedValue(InvoicePair pair);

    String reportValue(InvoicePair pair);

    boolean matches(InvoicePair pair);

    default ComparisonStatus status(InvoicePair pair) {
        if (pair.cancelled()) {
            return ComparisonStatus.CANCELLED;
        }
        if (!pair.complete()) {
            return ComparisonStatus.MISSING;
        }
        return matches(pair) ? ComparisonStatus.OK : ComparisonStatus.MISMATCH;
    }
}

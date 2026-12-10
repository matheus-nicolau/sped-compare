package sped.compare.compare;

public enum ComparisonStatus {
    OK("OK", "status-ok"),
    MISMATCH("Divergente", "status-mismatch"),
    MISSING("Ausente", "status-missing"),
    CANCELLED("Cancelada", "status-cancelled");

    private final String caption;
    private final String cssClass;

    ComparisonStatus(String caption, String cssClass) {
        this.caption = caption;
        this.cssClass = cssClass;
    }

    public String caption() {
        return caption;
    }

    public String cssClass() {
        return cssClass;
    }
}

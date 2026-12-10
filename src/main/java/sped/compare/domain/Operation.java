package sped.compare.domain;

public enum Operation {
    INBOUND("Entrada"),
    OUTBOUND("Saída");

    private final String caption;

    Operation(String caption) {
        this.caption = caption;
    }

    public String caption() {
        return caption;
    }

    public static Operation fromIndOper(String indOper) {
        return "1".equals(indOper) ? OUTBOUND : INBOUND;
    }
}

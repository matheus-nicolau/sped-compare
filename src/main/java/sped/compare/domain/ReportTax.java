package sped.compare.domain;

import java.math.BigDecimal;

public record ReportTax(String type, BigDecimal taxBase, BigDecimal rate, BigDecimal amount) {

    public boolean icms() {
        return "ICMS".equalsIgnoreCase(type);
    }
}

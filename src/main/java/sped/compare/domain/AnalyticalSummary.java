package sped.compare.domain;

import java.math.BigDecimal;

public record AnalyticalSummary(
        String cst,
        String cfop,
        BigDecimal rate,
        BigDecimal operationAmount,
        BigDecimal icmsBase,
        BigDecimal icmsAmount) {
}

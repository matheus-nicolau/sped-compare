package sped.compare.domain;

import java.math.BigDecimal;

public record InvoiceItem(
        String number,
        String itemCode,
        String description,
        BigDecimal quantity,
        String unit,
        BigDecimal itemAmount,
        BigDecimal discountAmount,
        String cst,
        String cfop,
        BigDecimal icmsBase,
        BigDecimal icmsRate,
        BigDecimal icmsAmount) {
}

package sped.compare.domain;

import java.math.BigDecimal;

public record ReportRow(int sheetRow, String cfop, BigDecimal accountingValue) {
}

package sped.compare.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class ReportInvoice {

    private final Operation operation;
    private final String number;
    private final String series;
    private final String kind;
    private final String participant;
    private final String document;
    private final LocalDate date;
    private final List<ReportRow> rows = new ArrayList<>();
    private final List<ReportTax> taxes = new ArrayList<>();

    public ReportInvoice(Operation operation, String number, String series, String kind,
                         String participant, String document, LocalDate date) {
        this.operation = operation;
        this.number = number;
        this.series = series;
        this.kind = kind;
        this.participant = participant;
        this.document = document;
        this.date = date;
    }

    public void addRow(ReportRow row) {
        rows.add(row);
    }

    public void addTax(ReportTax tax) {
        taxes.add(tax);
    }

    public Operation operation() {
        return operation;
    }

    public String number() {
        return number;
    }

    public String series() {
        return series;
    }

    public String kind() {
        return kind;
    }

    public String participant() {
        return participant;
    }

    public String document() {
        return document;
    }

    public LocalDate date() {
        return date;
    }

    public List<ReportRow> rows() {
        return List.copyOf(rows);
    }

    public List<ReportTax> taxes() {
        return List.copyOf(taxes);
    }

    public Set<String> cfops() {
        Set<String> cfops = new TreeSet<>();
        for (ReportRow l : rows) {
            if (!l.cfop().isBlank()) {
                cfops.add(l.cfop());
            }
        }
        return cfops;
    }

    public String cfopsText() {
        return String.join(", ", cfops());
    }

    public BigDecimal accountingValue() {
        return rows.stream().map(ReportRow::accountingValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal icmsAmount() {
        return taxes.stream().filter(ReportTax::icms).map(ReportTax::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String numberAndSeries() {
        return series == null || series.isBlank() ? number : number + " / " + series;
    }
}

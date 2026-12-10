package sped.compare.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record SpedFile(
        String company,
        String cnpj,
        String ie,
        String uf,
        LocalDate startDate,
        LocalDate endDate,
        List<Invoice> invoices,
        Map<String, Participant> participants,
        Map<String, Product> products) {

    public boolean inPeriod(LocalDate date) {
        return date != null && !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public List<Invoice> invoices(Operation operation) {
        return invoices.stream().filter(n -> n.operation() == operation).toList();
    }
}

package sped.compare.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public record Invoice(
        String recordType,
        Operation operation,
        boolean ownIssue,
        Participant participant,
        String model,
        String situationCode,
        String series,
        String number,
        String key,
        LocalDate documentDate,
        LocalDate entryExitDate,
        BigDecimal documentAmount,
        BigDecimal icmsBase,
        BigDecimal icmsAmount,
        List<InvoiceItem> items,
        List<AnalyticalSummary> summaries,
        List<String> additionalInfo,
        List<String> observations,
        List<String> originalLines) {

    public boolean cancelled() {
        return switch (situationCode) {
            case "02", "03", "04", "05" -> true;
            default -> false;
        };
    }

    public String situationDescription() {
        return switch (situationCode) {
            case "00" -> "Regular";
            case "01" -> "Regular extemporânea";
            case "02" -> "Cancelada";
            case "03" -> "Cancelada extemporânea";
            case "04" -> "Denegada";
            case "05" -> "Inutilizada";
            case "06" -> "Complementar";
            case "07" -> "Complementar extemporânea";
            case "08" -> "Regime especial";
            default -> situationCode;
        };
    }

    public Set<String> cfops() {
        return summaries.stream().map(AnalyticalSummary::cfop).filter(c -> !c.isBlank())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    public String cfopsText() {
        return String.join(", ", cfops());
    }

    public String participantName() {
        return participant == null ? "" : participant.name();
    }

    public String participantDocument() {
        return participant == null ? "" : participant.document();
    }

    public String numberAndSeries() {
        return series == null || series.isBlank() ? number : number + " / " + series;
    }

    public String documentType() {
        return switch (model) {
            case "55" -> "NF-e";
            case "65" -> "NFC-e";
            case "57" -> "CT-e";
            case "67" -> "CT-e OS";
            case "01", "1B" -> "NF";
            case "04" -> "NF Produtor";
            case "06" -> "NF Energia";
            case "07" -> "NF Transporte";
            case "08", "8B" -> "CTRC";
            case "21" -> "NF Comunicação";
            case "22" -> "NF Telecom";
            default -> "Mod. " + model;
        };
    }
}

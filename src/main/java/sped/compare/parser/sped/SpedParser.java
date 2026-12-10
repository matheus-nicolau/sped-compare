package sped.compare.parser.sped;

import sped.compare.domain.InvoiceItem;
import sped.compare.domain.Invoice;
import sped.compare.domain.Operation;
import sped.compare.domain.Participant;
import sped.compare.domain.Product;
import sped.compare.domain.AnalyticalSummary;
import sped.compare.domain.SpedFile;
import sped.compare.util.Dates;
import sped.compare.util.Numbers;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SpedParser {

    public SpedFile read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
            return read(reader);
        }
    }

    public SpedFile readText(String content) throws IOException {
        return read(new StringReader(content));
    }

    public SpedFile read(Reader reader) throws IOException {
        State e = new State();
        BufferedReader in = reader instanceof BufferedReader br ? br : new BufferedReader(reader);
        String row;
        while ((row = in.readLine()) != null) {
            if (!row.startsWith("|")) {
                continue;
            }
            Fields c = new Fields(row);
            String recordType = c.get(1);
            if ("9999".equals(recordType)) {
                break;
            }
            process(e, recordType, c, row);
        }
        e.closeInvoice();
        if (e.startDate == null) {
            throw new IOException("Arquivo não parece ser um SPED Fiscal: registro 0000 não encontrado.");
        }
        return new SpedFile(e.company, e.cnpj, e.ie, e.uf, e.startDate, e.endDate,
                List.copyOf(e.invoices), Map.copyOf(e.participants), Map.copyOf(e.products));
    }

    private void process(State e, String recordType, Fields c, String row) {
        if (e.invoice != null && isChild(e.invoice.recordType, recordType)) {
            e.invoice.rows.add(row);
            switch (recordType) {
                case "C110" -> e.invoice.additionalInfo.add(text(e.additionalInfo, c.get(2), c.get(3)));
                case "C170" -> e.invoice.items.add(item(e, c));
                case "C190", "D190" -> e.invoice.summaries.add(new AnalyticalSummary(c.get(2), c.get(3),
                        Numbers.fromSped(c.get(4)), Numbers.fromSped(c.get(5)),
                        Numbers.fromSped(c.get(6)), Numbers.fromSped(c.get(7))));
                case "C195", "D195" -> e.invoice.observations.add(text(e.standardObservations, c.get(2), c.get(3)));
            }
            return;
        }
        e.closeInvoice();
        switch (recordType) {
            case "0000" -> {
                e.startDate = Dates.fromSped(c.get(4));
                e.endDate = Dates.fromSped(c.get(5));
                e.company = c.get(6);
                e.cnpj = c.get(7);
                e.uf = c.get(9);
                e.ie = c.get(10);
            }
            case "0150" -> e.participants.put(c.get(2),
                    new Participant(c.get(2), c.get(3), c.get(5), c.get(6), c.get(7), c.get(8)));
            case "0200" -> e.products.put(c.get(2), new Product(c.get(2), c.get(3), c.get(6), c.get(8)));
            case "0450" -> e.additionalInfo.put(c.get(2), c.get(3));
            case "0460" -> e.standardObservations.put(c.get(2), c.get(3));
            case "C100" -> e.invoice = new InvoiceBuilder("C100", c, row, e,
                    8, 9, 10, 11, 12, 21, 22);
            case "D100" -> e.invoice = new InvoiceBuilder("D100", c, row, e,
                    9, 10, 11, 12, 15, 19, 20);
        }
    }

    private static boolean isChild(String parent, String recordType) {
        char block = parent.charAt(0);
        return recordType.length() == 4 && recordType.charAt(0) == block && recordType.charAt(1) == '1'
                && !recordType.equals(parent) && !recordType.endsWith("00");
    }

    private static String text(Map<String, String> table, String code, String complement) {
        String base = table.getOrDefault(code, "");
        if (complement == null || complement.isBlank()) {
            return base.isBlank() ? code : base;
        }
        return base.isBlank() ? complement : base + " - " + complement;
    }

    private static InvoiceItem item(State e, Fields c) {
        String code = c.get(3);
        String description = c.get(4);
        Product product = e.products.get(code);
        if (description.isBlank() && product != null) {
            description = product.description();
        }
        return new InvoiceItem(c.get(2), code, description, Numbers.fromSped(c.get(5)), c.get(6),
                Numbers.fromSped(c.get(7)), Numbers.fromSped(c.get(8)), c.get(10), c.get(11),
                Numbers.fromSped(c.get(13)), Numbers.fromSped(c.get(14)), Numbers.fromSped(c.get(15)));
    }

    private static final class Fields {
        private final String[] parts;

        Fields(String row) {
            this.parts = row.split("\\|", -1);
        }

        String get(int i) {
            return i < parts.length ? parts[i].trim() : "";
        }
    }

    private static final class State {
        String company = "";
        String cnpj = "";
        String ie = "";
        String uf = "";
        LocalDate startDate;
        LocalDate endDate;
        final Map<String, Participant> participants = new LinkedHashMap<>();
        final Map<String, Product> products = new LinkedHashMap<>();
        final Map<String, String> additionalInfo = new LinkedHashMap<>();
        final Map<String, String> standardObservations = new LinkedHashMap<>();
        final List<Invoice> invoices = new ArrayList<>();
        InvoiceBuilder invoice;

        void closeInvoice() {
            if (invoice != null) {
                invoices.add(invoice.build());
                invoice = null;
            }
        }
    }

    private static final class InvoiceBuilder {
        final String recordType;
        final Operation operation;
        final boolean ownIssue;
        final Participant participant;
        final String model;
        final String situationCode;
        final String series;
        final String number;
        final String key;
        final LocalDate documentDate;
        final LocalDate entryExitDate;
        final java.math.BigDecimal documentAmount;
        final java.math.BigDecimal icmsBase;
        final java.math.BigDecimal icmsAmount;
        final List<InvoiceItem> items = new ArrayList<>();
        final List<AnalyticalSummary> summaries = new ArrayList<>();
        final List<String> additionalInfo = new ArrayList<>();
        final List<String> observations = new ArrayList<>();
        final List<String> rows = new ArrayList<>();

        InvoiceBuilder(String recordType, Fields c, String row, State e,
                    int numberIndex, int keyIndex, int dateIndex, int entryExitDateIndex, int amountIndex, int baseIndex, int icmsIndex) {
            this.recordType = recordType;
            this.operation = Operation.fromIndOper(c.get(2));
            this.ownIssue = "0".equals(c.get(3));
            String participantCode = c.get(4);
            this.participant = participantCode.isBlank() ? null
                    : e.participants.getOrDefault(participantCode, new Participant(participantCode, participantCode, "", "", "", ""));
            this.model = c.get(5);
            this.situationCode = c.get(6);
            this.series = c.get(7);
            this.number = c.get(numberIndex);
            this.key = c.get(keyIndex);
            this.documentDate = Dates.fromSped(c.get(dateIndex));
            this.entryExitDate = Dates.fromSped(c.get(entryExitDateIndex));
            this.documentAmount = Numbers.fromSped(c.get(amountIndex));
            this.icmsBase = Numbers.fromSped(c.get(baseIndex));
            this.icmsAmount = Numbers.fromSped(c.get(icmsIndex));
            this.rows.add(row);
        }

        Invoice build() {
            return new Invoice(recordType, operation, ownIssue, participant, model, situationCode, series,
                    number, key, documentDate, entryExitDate, documentAmount, icmsBase, icmsAmount,
                    List.copyOf(items), List.copyOf(summaries), List.copyOf(additionalInfo),
                    List.copyOf(observations), List.copyOf(rows));
        }
    }
}

package sped.compare.parser.xls;

import sped.compare.domain.ReportRow;
import sped.compare.domain.ReportInvoice;
import sped.compare.domain.Operation;
import sped.compare.domain.ReportFile;
import sped.compare.domain.ReportTax;
import sped.compare.util.Dates;
import sped.compare.util.Numbers;
import sped.compare.util.TextUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class XlsReportParser {

    static final String COL_CODE = "Código";
    static final String COL_NUMBER = "Nota";
    static final String COL_SERIES = "Série";
    static final String COL_KIND = "Espécie";
    static final String COL_CFOP = "CFOP";
    static final String COL_ACCOUNTING_VALUE = "Valor Contábil";
    static final String COL_TYPE = "Tipo";
    static final String COL_TAX_BASE = "Base Cálculo";
    static final String COL_RATE = "Alíq.";
    static final String COL_AMOUNT = "Valor";
    static final String COL_DOCUMENT = "CNPJ/CPF/CEI/CAEPF";
    static final List<String> PARTICIPANT_COLUMNS = List.of("Fornecedor", "Cliente");
    static final List<String> DATE_COLUMNS = List.of("Data Entrada", "Data Emissão", "Data");
    static final String DAILY_TOTAL_MARKER = "Total Dia";

    private final BiffXlsReader reader = new BiffXlsReader();

    public ReportFile read(Path file, Operation operation, Predicate<LocalDate> inPeriod) throws IOException {
        return interpret(reader.read(file), operation, inPeriod);
    }

    public ReportFile interpret(Sheet sheet, Operation operation, Predicate<LocalDate> inPeriod) {
        Map<String, ReportInvoice> invoices = new LinkedHashMap<>();
        Map<String, Integer> columns = null;
        ReportInvoice currentInvoice = null;
        int outOfPeriod = 0;
        boolean headerFound = false;

        for (Sheet.Row row : sheet.rows()) {
            Object firstCell = row.cell(0);
            if (COL_CODE.equals(TextUtils.fromCell(firstCell))) {
                columns = mapHeader(row);
                headerFound = true;
                currentInvoice = null;
                continue;
            }
            if (columns == null) {
                continue;
            }
            if (firstCell instanceof Number) {
                LocalDate date = firstDate(row, columns);
                if (!inPeriod.test(date)) {
                    outOfPeriod++;
                    currentInvoice = null;
                    continue;
                }
                currentInvoice = registerInvoiceRow(invoices, row, columns, operation, date);
            } else if (DAILY_TOTAL_MARKER.equalsIgnoreCase(TextUtils.fromCell(firstCell))) {
                currentInvoice = null;
            } else if (currentInvoice != null && firstCell == null && isContinuation(row, columns)) {
                addTax(currentInvoice, row, columns);
            }
        }
        if (!headerFound) {
            throw new IllegalArgumentException(
                    "Cabeçalho do relatório não encontrado (coluna \"" + COL_CODE + "\").");
        }
        return new ReportFile(operation, List.copyOf(invoices.values()), outOfPeriod);
    }

    private static Map<String, Integer> mapHeader(Sheet.Row row) {
        Map<String, Integer> columns = new HashMap<>();
        row.cells().forEach((column, amount) -> columns.putIfAbsent(TextUtils.fromCell(amount), column));
        for (String required : List.of(COL_NUMBER, COL_SERIES, COL_CFOP, COL_ACCOUNTING_VALUE, COL_TYPE, COL_AMOUNT)) {
            if (!columns.containsKey(required)) {
                throw new IllegalArgumentException(
                        "Coluna obrigatória \"" + required + "\" não encontrada no relatório.");
            }
        }
        return columns;
    }

    private static ReportInvoice registerInvoiceRow(Map<String, ReportInvoice> invoices, Sheet.Row row,
                                                      Map<String, Integer> columns, Operation operation,
                                                      LocalDate date) {
        String number = TextUtils.fromCell(row.cell(columns.get(COL_NUMBER)));
        String series = TextUtils.fromCell(row.cell(columns.get(COL_SERIES)));
        String document = TextUtils.digits(TextUtils.fromCell(row.cell(columns.get(COL_DOCUMENT))));
        String key = TextUtils.stripLeadingZeros(number) + "|" + TextUtils.stripLeadingZeros(series) + "|" + document;

        ReportInvoice invoice = invoices.computeIfAbsent(key, k -> new ReportInvoice(operation, number, series,
                TextUtils.fromCell(row.cell(columns.get(COL_KIND))),
                participant(row, columns), document, date));
        invoice.addRow(new ReportRow(row.number() + 1,
                TextUtils.fromCell(row.cell(columns.get(COL_CFOP))),
                Numbers.fromCell(row.cell(columns.get(COL_ACCOUNTING_VALUE)))));
        addTax(invoice, row, columns);
        return invoice;
    }

    private static boolean isContinuation(Sheet.Row row, Map<String, Integer> columns) {
        return !TextUtils.fromCell(row.cell(columns.get(COL_TYPE))).isBlank()
                && row.cell(columns.get(COL_ACCOUNTING_VALUE)) == null;
    }

    private static void addTax(ReportInvoice invoice, Sheet.Row row, Map<String, Integer> columns) {
        String type = TextUtils.fromCell(row.cell(columns.get(COL_TYPE)));
        if (type.isBlank()) {
            return;
        }
        invoice.addTax(new ReportTax(type,
                Numbers.fromCell(row.cell(columns.get(COL_TAX_BASE))),
                Numbers.fromCell(row.cell(columns.get(COL_RATE))),
                Numbers.fromCell(row.cell(columns.get(COL_AMOUNT)))));
    }

    private static LocalDate firstDate(Sheet.Row row, Map<String, Integer> columns) {
        for (String name : DATE_COLUMNS) {
            LocalDate date = Dates.fromCell(row.cell(columns.get(name)));
            if (date != null) {
                return date;
            }
        }
        return null;
    }

    private static String participant(Sheet.Row row, Map<String, Integer> columns) {
        for (String name : PARTICIPANT_COLUMNS) {
            Integer column = columns.get(name);
            if (column != null) {
                return TextUtils.fromCell(row.cell(column));
            }
        }
        return "";
    }
}

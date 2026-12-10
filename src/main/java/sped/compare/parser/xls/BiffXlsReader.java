package sped.compare.parser.xls;

import org.apache.poi.hssf.record.FormulaRecord;
import org.apache.poi.hssf.record.LabelRecord;
import org.apache.poi.hssf.record.LabelSSTRecord;
import org.apache.poi.hssf.record.MulRKRecord;
import org.apache.poi.hssf.record.NumberRecord;
import org.apache.poi.hssf.record.RKRecord;
import org.apache.poi.hssf.record.RecordInputStream;
import org.apache.poi.hssf.record.SSTRecord;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class BiffXlsReader {

    private static final String WORKBOOK_STREAM = "Workbook";
    private static final String LEGACY_BOOK_STREAM = "Book";

    public Sheet read(Path file) throws IOException {
        try (POIFSFileSystem fs = new POIFSFileSystem(file.toFile(), true);
             InputStream in = openStream(fs)) {
            return new Sheet(toRows(readCells(new RecordInputStream(in))));
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IOException("Não foi possível ler a planilha " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }

    private static InputStream openStream(POIFSFileSystem fs) throws IOException {
        var root = fs.getRoot();
        if (root.hasEntryCaseInsensitive(WORKBOOK_STREAM)) {
            return root.createDocumentInputStream(root.getEntryCaseInsensitive(WORKBOOK_STREAM));
        }
        if (root.hasEntryCaseInsensitive(LEGACY_BOOK_STREAM)) {
            return root.createDocumentInputStream(root.getEntryCaseInsensitive(LEGACY_BOOK_STREAM));
        }
        throw new IOException("Arquivo não é uma planilha Excel 97-2003 (.xls).");
    }

    private static TreeMap<Integer, TreeMap<Integer, Object>> readCells(RecordInputStream records) {
        TreeMap<Integer, TreeMap<Integer, Object>> cells = new TreeMap<>();
        SSTRecord sharedStrings = null;
        while (records.hasNextRecord()) {
            records.nextRecord();
            switch (records.getSid()) {
                case SSTRecord.sid -> sharedStrings = new SSTRecord(records);
                case LabelSSTRecord.sid -> {
                    LabelSSTRecord r = new LabelSSTRecord(records);
                    String text = sharedStrings == null ? ""
                            : sharedStrings.getString(r.getSSTIndex()).getString();
                    store(cells, r.getRow(), r.getColumn(), text);
                }
                case LabelRecord.sid -> {
                    LabelRecord r = new LabelRecord(records);
                    store(cells, r.getRow(), r.getColumn(), r.getValue());
                }
                case NumberRecord.sid -> {
                    NumberRecord r = new NumberRecord(records);
                    store(cells, r.getRow(), r.getColumn(), r.getValue());
                }
                case RKRecord.sid -> {
                    RKRecord r = new RKRecord(records);
                    store(cells, r.getRow(), r.getColumn(), r.getRKNumber());
                }
                case MulRKRecord.sid -> {
                    MulRKRecord r = new MulRKRecord(records);
                    for (int i = 0; i < r.getNumColumns(); i++) {
                        store(cells, r.getRow(), r.getFirstColumn() + i, r.getRKNumberAt(i));
                    }
                }
                case FormulaRecord.sid -> {
                    FormulaRecord r = new FormulaRecord(records);
                    store(cells, r.getRow(), r.getColumn(), r.getValue());
                }
                default -> records.readRemainder();
            }
        }
        return cells;
    }

    private static void store(TreeMap<Integer, TreeMap<Integer, Object>> cells, int row, int column, Object amount) {
        cells.computeIfAbsent(row, l -> new TreeMap<>()).put(column, amount);
    }

    private static List<Sheet.Row> toRows(TreeMap<Integer, TreeMap<Integer, Object>> cells) {
        List<Sheet.Row> rows = new ArrayList<>(cells.size());
        cells.forEach((number, columns) -> rows.add(new Sheet.Row(number, Map.copyOf(columns))));
        return rows;
    }
}

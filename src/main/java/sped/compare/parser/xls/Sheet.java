package sped.compare.parser.xls;

import java.util.List;
import java.util.Map;

public record Sheet(List<Row> rows) {

    public record Row(int number, Map<Integer, Object> cells) {

        public Object cell(Integer column) {
            return column == null ? null : cells.get(column);
        }
    }
}

package sped.compare.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import sped.compare.util.Numbers;

import java.math.BigDecimal;
import java.util.function.Function;

final class Columns {

    private Columns() {
    }

    static <T> TableColumn<T, String> text(String title, double width, Function<T, String> amount) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(amount.apply(c.getValue())));
        return column;
    }

    static <T> TableColumn<T, String> rightAlignedText(String title, double width, Function<T, String> amount) {
        TableColumn<T, String> column = text(title, width, amount);
        column.setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 14 0 0;");
        return column;
    }

    static <T> TableColumn<T, BigDecimal> currency(String title, double width, Function<T, BigDecimal> amount) {
        TableColumn<T, BigDecimal> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(amount.apply(c.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Numbers.format(item));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        return column;
    }

    static <T> TableColumn<T, Number> number(String title, double width, Function<T, Number> amount) {
        TableColumn<T, Number> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(amount.apply(c.getValue())));
        column.setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 14 0 0;");
        return column;
    }
}

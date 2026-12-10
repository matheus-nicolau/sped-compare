package sped.compare.ui;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import sped.compare.search.InvoiceFilter;
import sped.compare.domain.Invoice;
import sped.compare.domain.Operation;
import sped.compare.domain.SpedFile;
import sped.compare.util.Dates;

import java.util.Comparator;
import java.util.List;

public final class InvoicesView {

    private static final String CANCELLED_STYLE_CLASS = "cancelled-row";

    private final Window window;
    private final SpedFile sped;
    private final VBox root = new VBox(12);
    private final Label count = new Label();

    public InvoicesView(Window window, SpedFile sped) {
        this.window = window;
        this.sped = sped;
        build();
    }

    public Parent root() {
        return root;
    }

    private void build() {
        root.getStyleClass().add("content");
        root.setPadding(new Insets(20));

        Label title = new Label(sped.company());
        title.getStyleClass().add("title");
        Label details = new Label("CNPJ %s  ·  IE %s  ·  %s  ·  Período %s a %s".formatted(sped.cnpj(), sped.ie(),
                sped.uf(), Dates.format(sped.startDate()), Dates.format(sped.endDate())));
        details.getStyleClass().add("subtitle");

        TextField searchField = new TextField();
        searchField.setPromptText("Pesquisar por CFOP, valor, número, participante ou descrição de item");
        searchField.getStyleClass().add("search");

        FilteredList<Invoice> filtered = new FilteredList<>(FXCollections.observableArrayList(
                sped.invoices().stream().sorted(Comparator.comparing(Invoice::operation)
                        .thenComparing(Invoice::documentDate, Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList()));
        searchField.textProperty().addListener((obs, previous, term) -> {
            filtered.setPredicate(InvoiceFilter.matching(term));
            updateCount(filtered.size());
        });

        TableView<Invoice> table = table();
        SortedList<Invoice> sortedInvoices = new SortedList<>(filtered);
        sortedInvoices.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedInvoices);
        VBox.setVgrow(table, Priority.ALWAYS);

        updateCount(filtered.size());
        count.getStyleClass().add("count");
        root.getChildren().addAll(new VBox(4, title, details), searchField, count, table);
    }

    private void updateCount(int shown) {
        long inbound = sped.invoices(Operation.INBOUND).size();
        long outbound = sped.invoices(Operation.OUTBOUND).size();
        count.setText("%d de %d notas  (%d entradas · %d saídas)  —  duplo clique abre os detalhes"
                .formatted(shown, sped.invoices().size(), inbound, outbound));
    }

    private TableView<Invoice> table() {
        TableView<Invoice> table = new TableView<>();
        table.setPlaceholder(new Label("Nenhuma nota encontrada."));
        table.getColumns().addAll(List.of(
                Columns.text("Operação", 80, n -> n.operation().caption()),
                Columns.text("Documento", 85, Invoice::documentType),
                Columns.number("Número", 90, n -> Long.parseLong("0" + n.number().replaceAll("\\D", ""))),
                Columns.text("Série", 55, Invoice::series),
                Columns.text("Data", 90, n -> Dates.format(n.documentDate())),
                Columns.text("Participante", 300, Invoice::participantName),
                Columns.text("CFOP", 110, Invoice::cfopsText),
                Columns.currency("Valor total", 115, Invoice::documentAmount),
                Columns.currency("ICMS", 100, Invoice::icmsAmount),
                Columns.text("Situação", 110, Invoice::situationDescription)));
        table.setRowFactory(t -> {
            TableRow<Invoice> row = new TableRow<>() {
                @Override
                protected void updateItem(Invoice invoice, boolean empty) {
                    super.updateItem(invoice, empty);
                    getStyleClass().remove(CANCELLED_STYLE_CLASS);
                    if (!empty && invoice != null && invoice.cancelled()) {
                        getStyleClass().add(CANCELLED_STYLE_CLASS);
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    InvoiceDetailView.open(window, row.getItem());
                }
            });
            return row;
        });
        return table;
    }
}

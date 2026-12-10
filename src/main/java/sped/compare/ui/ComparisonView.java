package sped.compare.ui;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import sped.compare.app.Session;
import sped.compare.compare.Comparison;
import sped.compare.compare.InvoicePair;
import sped.compare.compare.ComparisonStatus;
import sped.compare.domain.Operation;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class ComparisonView {

    private static final Predicate<InvoicePair> ALL = p -> true;

    private final Window window;
    private final Session session;
    private final Comparison comparison;
    private final VBox root = new VBox(12);
    private final CheckBox onlyProblems = new CheckBox("Mostrar somente divergentes e ausentes");

    public ComparisonView(Window window, Session session, Comparison comparison) {
        this.window = window;
        this.session = session;
        this.comparison = comparison;
        build();
    }

    public Parent root() {
        return root;
    }

    private void build() {
        root.getStyleClass().add("content");
        root.setPadding(new Insets(20));

        Label title = new Label("Comparação: " + comparison.title());
        title.getStyleClass().add("title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(12, title, spacer, legend(), onlyProblems);
        top.setAlignment(Pos.CENTER_LEFT);

        List<VBox> sections = session.comparedOperations().stream().map(this::section).toList();
        Node body = sections.size() == 1 ? sections.getFirst() : verticalSplit(sections);
        VBox.setVgrow(body, Priority.ALWAYS);

        root.getChildren().addAll(top, body);
    }

    private static SplitPane verticalSplit(List<VBox> sections) {
        SplitPane split = new SplitPane(sections.toArray(Node[]::new));
        split.setOrientation(Orientation.VERTICAL);
        return split;
    }

    private HBox legend() {
        HBox legend = new HBox(10);
        legend.setAlignment(Pos.CENTER_LEFT);
        for (ComparisonStatus status : ComparisonStatus.values()) {
            Label item = new Label(status.caption());
            item.getStyleClass().addAll("legend", status.cssClass());
            legend.getChildren().add(item);
        }
        return legend;
    }

    private VBox section(Operation operation) {
        List<InvoicePair> pairs = session.pairs().stream().filter(p -> p.operation() == operation).toList();
        FilteredList<InvoicePair> visibleRows = new FilteredList<>(FXCollections.observableArrayList(pairs));
        onlyProblems.selectedProperty().addListener((obs, previous, checked) ->
                visibleRows.setPredicate(checked ? this::isProblem : ALL));

        Label header = new Label(operation == Operation.INBOUND ? "ENTRADA" : "SAÍDA");
        header.getStyleClass().add("section-title");
        Label summary = new Label(summary(pairs));
        summary.getStyleClass().add("count");
        HBox bar = new HBox(16, header, summary);
        bar.setAlignment(Pos.CENTER_LEFT);

        TableView<InvoicePair> table = table();
        table.setItems(visibleRows);
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox box = new VBox(8, bar, table);
        box.setPadding(new Insets(8, 0, 8, 0));
        return box;
    }

    private boolean isProblem(InvoicePair pair) {
        ComparisonStatus status = comparison.status(pair);
        return status == ComparisonStatus.MISMATCH || status == ComparisonStatus.MISSING;
    }

    private String summary(List<InvoicePair> pairs) {
        Map<ComparisonStatus, Long> count = new EnumMap<>(ComparisonStatus.class);
        Arrays.stream(ComparisonStatus.values()).forEach(s -> count.put(s, 0L));
        pairs.forEach(p -> count.merge(comparison.status(p), 1L, Long::sum));
        return "%d notas  ·  %d OK  ·  %d divergentes  ·  %d ausentes  ·  %d canceladas".formatted(pairs.size(),
                count.get(ComparisonStatus.OK), count.get(ComparisonStatus.MISMATCH),
                count.get(ComparisonStatus.MISSING), count.get(ComparisonStatus.CANCELLED));
    }

    private TableView<InvoicePair> table() {
        TableView<InvoicePair> table = new TableView<>();
        table.setPlaceholder(new Label("Nenhuma nota."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<InvoicePair, String> sped = new TableColumn<>("SPED");
        sped.getColumns().addAll(List.of(
                Columns.text("Nota / Série", 120, p -> p.hasSped() ? p.sped().numberAndSeries() : ""),
                Columns.rightAlignedText(comparison.title(), 140, comparison::spedValue)));

        TableColumn<InvoicePair, String> report = new TableColumn<>("Relatório");
        report.getColumns().addAll(List.of(
                Columns.text("Nota / Série", 120, p -> p.hasReport() ? p.report().numberAndSeries() : ""),
                Columns.rightAlignedText(comparison.title(), 140, comparison::reportValue)));

        table.getColumns().addAll(List.of(sped, report,
                Columns.text("Status", 100, p -> comparison.status(p).caption()),
                Columns.text("Participante", 280, ComparisonView::participant)));
        table.setRowFactory(t -> coloredRow());
        return table;
    }

    private TableRow<InvoicePair> coloredRow() {
        TableRow<InvoicePair> row = new TableRow<>() {
            @Override
            protected void updateItem(InvoicePair pair, boolean empty) {
                super.updateItem(pair, empty);
                Arrays.stream(ComparisonStatus.values()).forEach(s -> getStyleClass().remove(s.cssClass()));
                if (!empty && pair != null) {
                    getStyleClass().add(comparison.status(pair).cssClass());
                }
            }
        };
        row.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && !row.isEmpty() && row.getItem().hasSped()) {
                InvoiceDetailView.open(window, row.getItem().sped());
            }
        });
        return row;
    }

    private static String participant(InvoicePair pair) {
        if (pair.hasSped() && !pair.sped().participantName().isBlank()) {
            return pair.sped().participantName();
        }
        return pair.hasReport() ? pair.report().participant() : "";
    }
}

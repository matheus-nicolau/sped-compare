package sped.compare.ui;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import sped.compare.domain.InvoiceItem;
import sped.compare.domain.Invoice;
import sped.compare.domain.AnalyticalSummary;
import sped.compare.util.Dates;
import sped.compare.util.Numbers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class InvoiceDetailView {

    private InvoiceDetailView() {
    }

    public static void open(Window owner, Invoice invoice) {
        TabPane tabs = new TabPane(
                tab("Cabeçalho (" + invoice.recordType() + ")", header(invoice)),
                tab("Itens (C170)", items(invoice)),
                tab("Resumo por CFOP (" + invoice.recordType().charAt(0) + "190)", summaries(invoice)),
                tab("Informações e observações", texts(invoice)),
                tab("Registros originais", records(invoice)));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("%s %s — %s".formatted(invoice.documentType(), invoice.numberAndSeries(), invoice.participantName()));
        Scene scene = new Scene(tabs, 1000, 560);
        scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        stage.setScene(scene);
        stage.show();
    }

    private static Tab tab(String title, Node content) {
        return new Tab(title, content);
    }

    private static GridPane header(Invoice invoice) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("Operação", invoice.operation().caption());
        fields.put("Emissão", invoice.ownIssue() ? "Própria" : "Terceiros");
        fields.put("Documento", invoice.documentType() + " (modelo " + invoice.model() + ")");
        fields.put("Situação", invoice.situationCode() + " - " + invoice.situationDescription());
        fields.put("Número / Série", invoice.numberAndSeries());
        fields.put("Chave", invoice.key());
        fields.put("Participante", invoice.participantName());
        fields.put("CNPJ / CPF", invoice.participantDocument());
        fields.put("Data do documento", Dates.format(invoice.documentDate()));
        fields.put("Data de entrada/saída", Dates.format(invoice.entryExitDate()));
        fields.put("Valor total", Numbers.format(invoice.documentAmount()));
        fields.put("Base de cálculo ICMS", Numbers.format(invoice.icmsBase()));
        fields.put("Valor ICMS", Numbers.format(invoice.icmsAmount()));
        fields.put("CFOP", invoice.cfopsText());

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(8);
        grid.setPadding(new Insets(20));
        int row = 0;
        for (Map.Entry<String, String> field : fields.entrySet()) {
            Label caption = new Label(field.getKey());
            caption.getStyleClass().add("field-label");
            Label amount = new Label(field.getValue());
            amount.setWrapText(true);
            grid.addRow(row++, caption, amount);
        }
        return grid;
    }

    private static TableView<InvoiceItem> items(Invoice invoice) {
        TableView<InvoiceItem> table = new TableView<>(FXCollections.observableArrayList(invoice.items()));
        table.setPlaceholder(new Label("Documento sem itens (C170) no SPED."));
        table.getColumns().addAll(List.of(
                Columns.text("Item", 45, InvoiceItem::number),
                Columns.text("Código", 110, InvoiceItem::itemCode),
                Columns.text("Descrição", 260, InvoiceItem::description),
                Columns.currency("Qtd.", 70, InvoiceItem::quantity),
                Columns.text("Un.", 45, InvoiceItem::unit),
                Columns.currency("Valor", 95, InvoiceItem::itemAmount),
                Columns.currency("Desconto", 80, InvoiceItem::discountAmount),
                Columns.text("CST", 50, InvoiceItem::cst),
                Columns.text("CFOP", 55, InvoiceItem::cfop),
                Columns.currency("BC ICMS", 90, InvoiceItem::icmsBase),
                Columns.currency("Alíq.", 55, InvoiceItem::icmsRate),
                Columns.currency("ICMS", 85, InvoiceItem::icmsAmount)));
        return table;
    }

    private static TableView<AnalyticalSummary> summaries(Invoice invoice) {
        TableView<AnalyticalSummary> table = new TableView<>(FXCollections.observableArrayList(invoice.summaries()));
        table.setPlaceholder(new Label("Documento sem registro analítico."));
        table.getColumns().addAll(List.of(
                Columns.text("CST", 70, AnalyticalSummary::cst),
                Columns.text("CFOP", 70, AnalyticalSummary::cfop),
                Columns.currency("Alíquota", 80, AnalyticalSummary::rate),
                Columns.currency("Valor da operação", 140, AnalyticalSummary::operationAmount),
                Columns.currency("BC ICMS", 120, AnalyticalSummary::icmsBase),
                Columns.currency("ICMS", 110, AnalyticalSummary::icmsAmount)));
        return table;
    }

    private static VBox texts(Invoice invoice) {
        List<String> rows = new ArrayList<>();
        invoice.additionalInfo().forEach(i -> rows.add("Inf. complementar: " + i));
        invoice.observations().forEach(o -> rows.add("Observação: " + o));
        TextArea area = readOnlyArea(rows.isEmpty() ? "Sem informações complementares ou observações."
                : String.join("\n", rows));
        VBox box = new VBox(area);
        box.setPadding(new Insets(12));
        return box;
    }

    private static VBox records(Invoice invoice) {
        TextArea area = readOnlyArea(String.join("\n", invoice.originalLines()));
        area.getStyleClass().add("monospace");
        VBox box = new VBox(area);
        box.setPadding(new Insets(12));
        return box;
    }

    private static TextArea readOnlyArea(String text) {
        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.setWrapText(false);
        VBox.setVgrow(area, Priority.ALWAYS);
        return area;
    }
}

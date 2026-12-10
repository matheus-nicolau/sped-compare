package sped.compare.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import sped.compare.compare.Comparison;
import sped.compare.compare.MissingInvoicesComparison;
import sped.compare.compare.CfopComparison;
import sped.compare.compare.IcmsComparison;
import sped.compare.compare.TotalAmountComparison;

import java.util.List;
import java.util.function.Consumer;

public final class SidebarView {

    private final VBox root = new VBox(6);
    private final ToggleGroup group = new ToggleGroup();
    private final ToggleButton invoices = button("Notas do SPED");
    private final List<ToggleButton> buttonsRequiringFiles;

    public SidebarView(Runnable onShowInvoices, Consumer<Comparison> onCompare, Runnable onChangeFiles) {
        root.getStyleClass().add("sidebar");
        root.setPadding(new Insets(16, 10, 16, 10));
        root.setPrefWidth(200);

        Label title = new Label("SPED Compare");
        title.getStyleClass().add("sidebar-title");

        invoices.setOnAction(e -> onShowInvoices.run());

        Label comparisonsSection = new Label("COMPARAÇÕES");
        comparisonsSection.getStyleClass().add("sidebar-section");

        ToggleButton cfop = comparisonButton(new CfopComparison(), onCompare);
        ToggleButton icms = comparisonButton(new IcmsComparison(), onCompare);
        ToggleButton total = comparisonButton(new TotalAmountComparison(), onCompare);
        ToggleButton missing = comparisonButton(new MissingInvoicesComparison(), onCompare);

        ToggleButton changeFiles = button("Trocar arquivos");
        changeFiles.setOnAction(e -> onChangeFiles.run());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        buttonsRequiringFiles = List.of(invoices, cfop, icms, total, missing);
        root.getChildren().addAll(title, new Separator(), invoices, comparisonsSection,
                cfop, icms, total, missing, spacer, changeFiles);
        setEnabled(false);
    }

    public Parent root() {
        return root;
    }

    public void setEnabled(boolean enabled) {
        buttonsRequiringFiles.forEach(b -> b.setDisable(!enabled));
    }

    public void selectInvoices() {
        group.selectToggle(invoices);
    }

    public void selectNone() {
        group.selectToggle(null);
    }

    private ToggleButton comparisonButton(Comparison comparison, Consumer<Comparison> onCompare) {
        ToggleButton button = button(comparison.title());
        button.setOnAction(e -> onCompare.accept(comparison));
        return button;
    }

    private ToggleButton button(String text) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(group);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("sidebar-button");
        button.addEventFilter(ActionEvent.ACTION, e -> button.setSelected(true));
        return button;
    }
}

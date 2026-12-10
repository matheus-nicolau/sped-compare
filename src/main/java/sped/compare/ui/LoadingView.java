package sped.compare.ui;

import javafx.beans.binding.BooleanBinding;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import sped.compare.app.FileLoader;
import sped.compare.app.Session;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class LoadingView {

    private final Window window;
    private final Consumer<Session> onLoaded;
    private final VBox root = new VBox(24);
    private final FileSelector sped = new FileSelector("SPED Fiscal", "Arquivo SPED (*.txt)", "*.txt");
    private final FileSelector inbound = new FileSelector("Relatório de Entradas", "Excel 97-2003 (*.xls)", "*.xls");
    private final FileSelector outbound = new FileSelector("Relatório de Saídas", "Excel 97-2003 (*.xls)", "*.xls");
    private final Button process = new Button("Processar");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label step = new Label();
    private File lastFolder;

    public LoadingView(Window window, Consumer<Session> onLoaded) {
        this.window = window;
        this.onLoaded = onLoaded;
        build();
    }

    public Parent root() {
        return root;
    }

    private void build() {
        root.getStyleClass().add("content");
        root.setPadding(new Insets(40));
        root.setAlignment(Pos.TOP_LEFT);

        Label title = new Label("Carregar arquivos");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Selecione ou arraste o SPED Fiscal e ao menos um dos relatórios "
                + "(entradas e/ou saídas). Somente as operações dos relatórios informados serão comparadas.");
        subtitle.getStyleClass().add("subtitle");
        subtitle.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(14);
        List<FileSelector> selectors = List.of(sped, inbound, outbound);
        for (int i = 0; i < selectors.size(); i++) {
            selectors.get(i).addTo(grid, i);
        }

        process.getStyleClass().add("primary-button");
        process.setDefaultButton(true);
        process.disableProperty().bind(sped.empty.or(inbound.empty.and(outbound.empty)));
        process.setOnAction(e -> process());

        progress.setVisible(false);
        progress.setPrefSize(28, 28);
        HBox actions = new HBox(12, process, progress, step);
        actions.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().addAll(new VBox(4, title, subtitle), grid, actions);
    }

    private void process() {
        Path spedFile = sped.path().orElseThrow();
        Optional<Path> inboundFile = inbound.path();
        Optional<Path> outboundFile = outbound.path();
        Task<Session> task = new Task<>() {
            @Override
            protected Session call() throws Exception {
                return new FileLoader().load(spedFile, inboundFile, outboundFile, this::updateMessage);
            }
        };
        step.textProperty().bind(task.messageProperty());
        progress.visibleProperty().bind(task.runningProperty());
        root.disableProperty().bind(task.runningProperty());
        task.setOnSucceeded(e -> {
            release();
            onLoaded.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            release();
            Throwable error = task.getException();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.initOwner(window);
            alert.setTitle("Erro ao carregar");
            alert.setHeaderText("Não foi possível processar os arquivos.");
            alert.setContentText(error.getMessage() == null ? error.toString() : error.getMessage());
            alert.showAndWait();
        });
        Thread thread = new Thread(task, "file-loading");
        thread.setDaemon(true);
        thread.start();
    }

    private void release() {
        step.textProperty().unbind();
        step.setText("");
        progress.visibleProperty().unbind();
        progress.setVisible(false);
        root.disableProperty().unbind();
        root.setDisable(false);
    }

    private final class FileSelector {
        private final String caption;
        private final FileChooser.ExtensionFilter extensionFilter;
        private final String extension;
        private final TextField field = new TextField();
        private final BooleanBinding empty = field.textProperty().isEmpty();

        FileSelector(String caption, String filterDescription, String pattern) {
            this.caption = caption;
            this.extensionFilter = new FileChooser.ExtensionFilter(filterDescription, pattern);
            this.extension = pattern.substring(1).toLowerCase();
            field.setEditable(false);
            field.setPromptText("Nenhum arquivo selecionado");
            field.setPrefColumnCount(50);
            acceptDragAndDrop();
        }

        void addTo(GridPane grid, int row) {
            Label label = new Label(caption);
            label.getStyleClass().add("field-label");
            Button selectButton = new Button("Selecionar...");
            selectButton.setOnAction(e -> choose());
            Button clearButton = new Button("Limpar");
            clearButton.disableProperty().bind(empty);
            clearButton.setOnAction(e -> field.clear());
            GridPane.setHgrow(field, Priority.ALWAYS);
            grid.addRow(row, label, field, selectButton, clearButton);
        }

        Optional<Path> path() {
            return field.getText().isBlank() ? Optional.empty() : Optional.of(Path.of(field.getText()));
        }

        private void choose() {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(caption);
            chooser.getExtensionFilters().add(extensionFilter);
            if (lastFolder != null && lastFolder.isDirectory()) {
                chooser.setInitialDirectory(lastFolder);
            }
            File file = chooser.showOpenDialog(window);
            if (file != null) {
                select(file);
            }
        }

        private void acceptDragAndDrop() {
            field.setOnDragOver(e -> {
                if (draggedFile(e.getDragboard().getFiles()) != null) {
                    e.acceptTransferModes(TransferMode.COPY);
                }
                e.consume();
            });
            field.setOnDragDropped(e -> {
                File file = draggedFile(e.getDragboard().getFiles());
                if (file != null) {
                    select(file);
                }
                e.setDropCompleted(file != null);
                e.consume();
            });
        }

        private File draggedFile(List<File> files) {
            if (files == null || files.size() != 1) {
                return null;
            }
            File file = files.getFirst();
            return file.getName().toLowerCase().endsWith(extension) ? file : null;
        }

        private void select(File file) {
            field.setText(file.getAbsolutePath());
            lastFolder = file.getParentFile();
        }
    }
}

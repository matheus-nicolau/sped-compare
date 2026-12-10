package sped.compare.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import sped.compare.ui.MainView;

import java.util.Objects;

public class SpedCompareApp extends Application {

    @Override
    public void start(Stage stage) {
        MainView main = new MainView(stage);
        Scene scene = new Scene(main.root(), 1280, 800);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/sped/compare/ui/app.css")).toExternalForm());
        stage.setTitle("SPED Compare");
        stage.setScene(scene);
        stage.setMinWidth(960);
        stage.setMinHeight(600);
        stage.show();
    }
}

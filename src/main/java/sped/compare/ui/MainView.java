package sped.compare.ui;

import javafx.scene.Parent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import sped.compare.app.Session;
import sped.compare.compare.Comparison;

public final class MainView {

    private final Stage stage;
    private final BorderPane root = new BorderPane();
    private final SidebarView sidebar;
    private final LoadingView loading;
    private Session session;

    public MainView(Stage stage) {
        this.stage = stage;
        this.sidebar = new SidebarView(this::showInvoices, this::showComparison, this::showLoading);
        this.loading = new LoadingView(stage, this::sessionLoaded);
        root.setLeft(sidebar.root());
        showLoading();
    }

    public Parent root() {
        return root;
    }

    private void sessionLoaded(Session newSession) {
        this.session = newSession;
        sidebar.setEnabled(true);
        showInvoices();
    }

    private void showLoading() {
        sidebar.selectNone();
        root.setCenter(loading.root());
    }

    private void showInvoices() {
        sidebar.selectInvoices();
        root.setCenter(new InvoicesView(stage, session.sped()).root());
    }

    private void showComparison(Comparison comparison) {
        root.setCenter(new ComparisonView(stage, session, comparison).root());
    }
}

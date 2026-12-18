import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class mag extends Application {

    public static class Entry {
        private String f1;
        private String f2;
        private String f3;

        public Entry(String f1, String f2, String f3) {
            this.f1 = f1;
            this.f2 = f2;
            this.f3 = f3;
        }

        public String getF1() { return f1; }
        public String getF2() { return f2; }
        public String getF3() { return f3; }
        public void setF1(String f1) { this.f1 = f1; }
        public void setF2(String f2) { this.f2 = f2; }
        public void setF3(String f3) { this.f3 = f3; }
    }

    ObservableList<Entry> students = FXCollections.observableArrayList(new Entry("Amine", "20", "L2"));
    ObservableList<Entry> teachers = FXCollections.observableArrayList(new Entry("Karim", "Java", "karim@school.dz"));
    ObservableList<Entry> grades = FXCollections.observableArrayList(new Entry("Amine", "Java", "15"));

    public void start(Stage stage) {
        Label title = new Label("School Management System");
        TextField user = new TextField();
        user.setPromptText("Username");
        PasswordField pass = new PasswordField();
        pass.setPromptText("Password");
        Label error = new Label();
        Button login = new Button("Login");

        login.setOnAction(e -> {
            if (user.getText().equals("admin") && pass.getText().equals("admin")) {
                TabPane tabs = new TabPane();
                tabs.getTabs().add(makeTab("Students", students, "Name", "Age", "Level"));
                tabs.getTabs().add(makeTab("Teachers", teachers, "Name", "Subject", "Email"));
                tabs.getTabs().add(makeTab("Grades", grades, "Student", "Subject", "Score"));
                tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
                stage.setScene(new Scene(tabs, 700, 500));
            } else {
                error.setText("Wrong username or password");
            }
        });

        VBox box = new VBox(10, title, user, pass, login, error);
        box.setPadding(new Insets(30));
        stage.setScene(new Scene(box, 300, 250));
        stage.setTitle("School Management");
        stage.show();
    }

    Tab makeTab(String name, ObservableList<Entry> data, String l1, String l2, String l3) {
        TextField t1 = new TextField();
        TextField t2 = new TextField();
        TextField t3 = new TextField();
        t1.setPromptText(l1);
        t2.setPromptText(l2);
        t3.setPromptText(l3);

        TableView<Entry> table = new TableView<>(data);
        table.getColumns().add(makeColumn(l1, "f1"));
        table.getColumns().add(makeColumn(l2, "f2"));
        table.getColumns().add(makeColumn(l3, "f3"));

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                t1.setText(selected.getF1());
                t2.setText(selected.getF2());
                t3.setText(selected.getF3());
            }
        });

        Button add = new Button("Add");
        add.setOnAction(e -> {
            if (t1.getText().isEmpty() || t2.getText().isEmpty() || t3.getText().isEmpty()) {
                return;
            }
            data.add(new Entry(t1.getText(), t2.getText(), t3.getText()));
            t1.clear();
            t2.clear();
            t3.clear();
        });

        Button update = new Button("Update");
        update.setOnAction(e -> {
            Entry selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            selected.setF1(t1.getText());
            selected.setF2(t2.getText());
            selected.setF3(t3.getText());
            table.refresh();
        });

        Button delete = new Button("Delete");
        delete.setOnAction(e -> {
            Entry selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                data.remove(selected);
            }
        });

        VBox box = new VBox(10, new HBox(10, t1, t2, t3), new HBox(10, add, update, delete), table);
        box.setPadding(new Insets(10));
        return new Tab(name, box);
    }

    TableColumn<Entry, String> makeColumn(String title, String field) {
        TableColumn<Entry, String> column = new TableColumn<>(title);
        column.setCellValueFactory(new PropertyValueFactory<>(field));
        column.setPrefWidth(200);
        return column;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
}

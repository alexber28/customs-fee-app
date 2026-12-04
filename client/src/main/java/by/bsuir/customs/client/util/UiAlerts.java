package by.bsuir.customs.client.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

public final class UiAlerts {
    private UiAlerts() {
    }

    public static void info(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void error(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText("Операция не выполнена");
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showValidationErrors(String header, List<String> violations) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Протокол форматно-логического контроля (ФЛК)");
        alert.setHeaderText(header);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < violations.size(); i++) {
            sb.append(i + 1).append(". ").append(violations.get(i)).append("\n");
        }

        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(10);
        area.setPrefWidth(560);
        VBox.setVgrow(area, Priority.ALWAYS);

        alert.getDialogPane().setContent(new VBox(area));
        alert.showAndWait();
    }

    public static boolean confirm(String title, String question) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(question);
        Optional<ButtonType> res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }
}
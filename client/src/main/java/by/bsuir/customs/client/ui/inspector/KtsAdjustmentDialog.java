package by.bsuir.customs.client.ui.inspector;

import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.ui.SceneNavigator;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.KtsAdjustmentDto;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.DeclarationItem;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Диалоговое окно проведения корректировки таможенной стоимости (КТС) инспектором (Функция 11).
 */
public class KtsAdjustmentDialog {

    public static boolean showAndApply(CustomsDeclaration declaration) {
        final boolean[] applied = {false};

        Stage stage = new Stage();
        stage.initOwner(SceneNavigator.getPrimaryStage());
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Корректировка таможенной стоимости (КТС) — ДТ " + declaration.getRegistrationNumber());

        Label header = new Label("Укажите величину корректировки таможенной стоимости (± BYN) по товарным позициям:");
        header.getStyleClass().add("section-header");

        GridPane itemsGrid = new GridPane();
        itemsGrid.setHgap(12);
        itemsGrid.setVgap(8);
        itemsGrid.setPadding(new Insets(10));

        itemsGrid.addRow(0,
                bold("№ (Гр.32)"),
                bold("ТН ВЭД (Гр.33)"),
                bold("Наименование товара"),
                bold("Текущая ТС, BYN (Гр.45)"),
                bold("Сумма КТС (± BYN)"));

        Map<Integer, TextField> adjustmentFields = new LinkedHashMap<>();
        int row = 1;
        for (DeclarationItem item : declaration.getItems()) {
            TextField adjField = new TextField(String.valueOf(item.getKtsAdjustmentByn()));
            adjField.setPrefWidth(130);
            adjustmentFields.put(item.getItemNumber(), adjField);

            itemsGrid.addRow(row++,
                    new Label(String.valueOf(item.getItemNumber())),
                    new Label(item.getTnvedCode()),
                    new Label(item.getDescription()),
                    new Label(item.getCustomsValueByn() + " BYN"),
                    adjField);
        }

        ScrollPane scrollPane = new ScrollPane(itemsGrid);
        scrollPane.setFitToWidth(true);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        TextArea reasonArea = new TextArea(
                declaration.getInspectorComment() != null ? declaration.getInspectorComment()
                        : "КТС по резервному методу (ст. 45 ТК ЕАЭС): выявлено занижение таможенной стоимости");
        reasonArea.setPrefRowCount(3);
        reasonArea.setWrapText(true);

        Button applyBtn = new Button("Применить КТС и пересчитать платежи");
        applyBtn.getStyleClass().add("btn-warning");
        applyBtn.setOnAction(e -> {
            Map<Integer, BigDecimal> map = new LinkedHashMap<>();
            try {
                for (Map.Entry<Integer, TextField> entry : adjustmentFields.entrySet()) {
                    map.put(entry.getKey(), new BigDecimal(entry.getValue().getText().trim()));
                }
            } catch (NumberFormatException ex) {
                UiAlerts.error("Ошибка формата числа", "Введите корректные числовые суммы КТС в BYN (например: 1500.00).");
                return;
            }

            KtsAdjustmentDto dto = new KtsAdjustmentDto(declaration.getId(), map, reasonArea.getText());
            Response resp = ServerConnector.getInstance().send(CommandType.APPLY_KTS_ADJUSTMENT, dto);
            if (!resp.isSuccess()) {
                UiAlerts.error("Ошибка проведения КТС", resp.getMessage());
                return;
            }
            CustomsDeclaration updated = resp.getDataAs(CustomsDeclaration.class);
            applied[0] = true;
            UiAlerts.info("КТС успешно выполнена",
                    "Обновлённая таможенная стоимость (Гр.12): " + updated.getTotalCustomsValueByn() + " BYN\n" +
                            "Таможенные сборы: " + updated.getTotalFeeByn() + " BYN\n" +
                            "Новая итоговая сумма платежей: " + updated.getTotalPaymentsByn() + " BYN");
            stage.close();
        });

        Button cancelBtn = new Button("Отмена");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> stage.close());

        HBox buttons = new HBox(10, applyBtn, cancelBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(12,
                header,
                scrollPane,
                bold("Основание проведения КТС и комментарий инспектора:"),
                reasonArea,
                buttons);
        root.setPadding(new Insets(16));

        Scene scene = new Scene(root, 840, 500);
        scene.getStylesheets().add(Objects.requireNonNull(
                SceneNavigator.class.getResource("/css/styles.css")).toExternalForm());
        stage.setScene(scene);
        stage.showAndWait();
        return applied[0];
    }

    private static Label bold(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight: bold;");
        return l;
    }
}
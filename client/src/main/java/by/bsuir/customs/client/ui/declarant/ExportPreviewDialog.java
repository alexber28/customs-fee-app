package by.bsuir.customs.client.ui.declarant;

import by.bsuir.customs.client.ui.SceneNavigator;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.ExportDocumentDto;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Модальное окно предпросмотра и сохранения электронной копии ДТ (XML) и печатного бланка (HTML).
 */
public class ExportPreviewDialog {

    public static void show(ExportDocumentDto dto) {
        Stage stage = new Stage();
        stage.initOwner(SceneNavigator.getPrimaryStage());
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Экспорт таможенной декларации " + (dto.registrationNumber() != null ? dto.registrationNumber() : ""));

        TextArea xmlArea = new TextArea(dto.xmlContent());
        xmlArea.setEditable(false);
        xmlArea.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 12px;");
        VBox.setVgrow(xmlArea, Priority.ALWAYS);

        Button saveXmlBtn = new Button("Сохранить XML на диск...");
        saveXmlBtn.getStyleClass().add("btn-primary");
        saveXmlBtn.setOnAction(e -> saveFile(stage, dto.xmlFileName(), "XML файлы (*.xml)", "*.xml", dto.xmlContent()));

        VBox xmlTabContent = new VBox(10, new HBox(10, saveXmlBtn), xmlArea);
        xmlTabContent.setPadding(new Insets(12));

        TextArea htmlArea = new TextArea(dto.htmlContent());
        htmlArea.setEditable(false);
        htmlArea.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 12px;");
        VBox.setVgrow(htmlArea, Priority.ALWAYS);

        Button saveHtmlBtn = new Button("Сохранить печатный бланк (.html)...");
        saveHtmlBtn.getStyleClass().add("btn-primary");
        saveHtmlBtn.setOnAction(e -> saveFile(stage, dto.htmlFileName(), "HTML печатная форма (*.html)", "*.html", dto.htmlContent()));

        Button openBrowserBtn = new Button("Открыть бланк в браузере (для печати / PDF)");
        openBrowserBtn.getStyleClass().add("btn-success");
        openBrowserBtn.setOnAction(e -> openHtmlInBrowser(dto));

        VBox htmlTabContent = new VBox(10, new HBox(10, saveHtmlBtn, openBrowserBtn), htmlArea);
        htmlTabContent.setPadding(new Insets(12));

        TabPane tabs = new TabPane(
                new Tab("Электронная копия ЕАЭС (XML)", xmlArea.getParent() != null ? xmlTabContent : xmlTabContent),
                new Tab("Печатный бланк ДТ (HTML / PDF)", htmlTabContent)
        );
        tabs.getTabs().forEach(t -> t.setClosable(false));

        Button closeBtn = new Button("Закрыть");
        closeBtn.getStyleClass().add("btn-secondary");
        closeBtn.setOnAction(e -> stage.close());

        HBox bottom = new HBox(closeBtn);
        bottom.setAlignment(Pos.CENTER_RIGHT);
        bottom.setPadding(new Insets(10, 14, 10, 14));

        BorderPane root = new BorderPane();
        root.setCenter(tabs);
        root.setBottom(bottom);

        Scene scene = new Scene(root, 900, 620);
        scene.getStylesheets().add(Objects.requireNonNull(
                SceneNavigator.class.getResource("/css/styles.css")).toExternalForm());
        stage.setScene(scene);
        stage.showAndWait();
    }

    private static void saveFile(Stage owner, String defaultName, String filterDesc, String ext, String content) {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName(defaultName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(filterDesc, ext));
        File target = chooser.showSaveDialog(owner);
        if (target != null) {
            try {
                Files.writeString(target.toPath(), content, StandardCharsets.UTF_8);
                UiAlerts.info("Файл сохранён", "Документ успешно сохранён:\n" + target.getAbsolutePath());
            } catch (Exception ex) {
                UiAlerts.error("Ошибка записи файла", ex.getMessage());
            }
        }
    }

    private static void openHtmlInBrowser(ExportDocumentDto dto) {
        try {
            Path tempFile = Files.createTempFile("customs_dt_", ".html");
            Files.writeString(tempFile, dto.htmlContent(), StandardCharsets.UTF_8);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(tempFile.toUri());
            } else {
                UiAlerts.info("Временный файл создан", "Откройте файл вручную:\n" + tempFile.toAbsolutePath());
            }
        } catch (Exception ex) {
            UiAlerts.error("Не удалось открыть браузер", ex.getMessage());
        }
    }
}
package by.bsuir.customs.client.ui.inspector;

import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.ui.SceneNavigator;
import by.bsuir.customs.client.ui.admin.PaymentReportPane;
import by.bsuir.customs.client.ui.declarant.DeclarationEditorDialog;
import by.bsuir.customs.client.ui.declarant.ExportPreviewDialog;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.DeclarationSearchFilter;
import by.bsuir.customs.common.dto.ExportDocumentDto;
import by.bsuir.customs.common.dto.InspectorDecisionDto;
import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Рабочее место должностного лица таможенного органа (Таможенного инспектора).
 */
public class InspectorMainView extends BorderPane {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final ObservableList<CustomsDeclaration> declarations = FXCollections.observableArrayList();
    private TableView<CustomsDeclaration> table;

    private TextField regField;
    private ComboBox<ProcedureType> procCombo;
    private ComboBox<DeclarationStatus> statusCombo;

    public InspectorMainView() {
        setTop(SceneNavigator.createTopBar("АИС «Таможенные сборы и ДТ» — Рабочее место Таможенного инспектора"));

        Tab tabControl = new Tab("Таможенный контроль деклараций", buildControlPane());
        Tab tabAnalytics = new Tab("Сводная отчётность по платежам", new PaymentReportPane());
        TabPane tabs = new TabPane(tabControl, tabAnalytics);
        tabs.getTabs().forEach(t -> t.setClosable(false));

        setCenter(tabs);
        loadDeclarations();
    }

    private VBox buildControlPane() {
        regField = new TextField();
        regField.setPromptText("Поиск по рег. номеру ДТ...");
        regField.setPrefWidth(200);

        procCombo = new ComboBox<>();
        procCombo.getItems().add(null);
        procCombo.getItems().addAll(ProcedureType.values());
        procCombo.setPromptText("Все процедуры");

        statusCombo = new ComboBox<>();
        statusCombo.getItems().add(null);
        statusCombo.getItems().addAll(
                DeclarationStatus.SUBMITTED,
                DeclarationStatus.KT_ADJUSTED,
                DeclarationStatus.RETURNED,
                DeclarationStatus.RELEASED,
                DeclarationStatus.REJECTED
        );
        statusCombo.setValue(DeclarationStatus.SUBMITTED); // По умолчанию сразу открываем очередь на проверку!

        Button filterBtn = new Button("Применить фильтр");
        filterBtn.getStyleClass().add("btn-primary");
        filterBtn.setOnAction(e -> loadDeclarations());

        Button showAllBtn = new Button("Показать все ДТ");
        showAllBtn.getStyleClass().add("btn-secondary");
        showAllBtn.setOnAction(e -> {
            regField.clear();
            procCombo.setValue(null);
            statusCombo.setValue(null);
            loadDeclarations();
        });

        HBox filterBar = new HBox(10, new Label("Статус:"), statusCombo, procCombo, regField, filterBtn, showAllBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card-pane");

        // Панель решений таможенного контроля
        Button inspectCardBtn = new Button("Просмотреть карточку ДТ");
        inspectCardBtn.getStyleClass().add("btn-primary");
        inspectCardBtn.setOnAction(e -> openReadOnlyCard());

        Button printFormBtn = new Button("Печатный бланк / XML");
        printFormBtn.getStyleClass().add("btn-secondary");
        printFormBtn.setOnAction(e -> openExportPreview());

        Button ktsBtn = new Button("Провести КТС (пересчёт ТС)");
        ktsBtn.getStyleClass().add("btn-warning");
        ktsBtn.setOnAction(e -> runKtsForSelected());

        Button releaseBtn = new Button("Выпуск разрешён");
        releaseBtn.getStyleClass().add("btn-success");
        releaseBtn.setOnAction(e -> makeDecision(DeclarationStatus.RELEASED,
                "Таможенный контроль завершён без нарушений. Выпуск товаров разрешён."));

        Button returnBtn = new Button("Вернуть на доработку");
        returnBtn.getStyleClass().add("btn-warning");
        returnBtn.setOnAction(e -> makeDecision(DeclarationStatus.RETURNED,
                "Требуется уточнение сведений в графах 31/33 и подтверждающих документах (гр. 44)."));

        Button rejectBtn = new Button("Отказать в выпуске");
        rejectBtn.getStyleClass().add("btn-danger");
        rejectBtn.setOnAction(e -> makeDecision(DeclarationStatus.REJECTED,
                "Отказано в выпуске товаров на основании ст. 125 ТК ЕАЭС (несоблюдение условий помещения под процедуру)."));

        HBox controlBar = new HBox(10, inspectCardBtn, printFormBtn, ktsBtn, new Separator(), releaseBtn, returnBtn, rejectBtn);
        controlBar.setAlignment(Pos.CENTER_LEFT);

        table = new TableView<>(declarations);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<CustomsDeclaration, String> cReg = new TableColumn<>("Регистрационный номер ДТ");
        cReg.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRegistrationNumber()));

        TableColumn<CustomsDeclaration, String> cProc = new TableColumn<>("Процедура");
        cProc.setMaxWidth(100);
        cProc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProcedureType().getShortCode()));

        TableColumn<CustomsDeclaration, String> cStatus = new TableColumn<>("Текущий статус");
        cStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDisplayName()));

        TableColumn<CustomsDeclaration, String> cDecl = new TableColumn<>("Декларант");
        cDecl.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDeclarantName()));

        TableColumn<CustomsDeclaration, String> cParties = new TableColumn<>("Отправитель -> Получатель");
        cParties.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getConsignorName() + " -> " + c.getValue().getConsigneeName()));

        TableColumn<CustomsDeclaration, String> cCv = new TableColumn<>("ТС (Гр.12), BYN");
        cCv.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalCustomsValueByn())));

        TableColumn<CustomsDeclaration, String> cFee = new TableColumn<>("Сбор, BYN");
        cFee.setMaxWidth(105);
        cFee.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalFeeByn())));

        TableColumn<CustomsDeclaration, String> cTotal = new TableColumn<>("Итого к уплате, BYN");
        cTotal.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalPaymentsByn())));

        TableColumn<CustomsDeclaration, String> cSub = new TableColumn<>("Подана");
        cSub.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getSubmittedAt() != null ? c.getValue().getSubmittedAt().format(DT_FMT) : "-"));

        table.getColumns().addAll(cReg, cProc, cStatus, cDecl, cParties, cCv, cFee, cTotal, cSub);
        table.setRowFactory(tv -> {
            TableRow<CustomsDeclaration> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) openReadOnlyCard();
            });
            return row;
        });

        VBox box = new VBox(12, filterBar, controlBar, table);
        box.setPadding(new Insets(14));
        return box;
    }

    @SuppressWarnings("unchecked")
    private void loadDeclarations() {
        DeclarationSearchFilter filter = new DeclarationSearchFilter(
                regField.getText(), null, procCombo.getValue(), statusCombo.getValue(), null, null);
        Response resp = ServerConnector.getInstance().send(CommandType.SEARCH_DECLARATIONS, filter);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка загрузки очереди", resp.getMessage());
            return;
        }
        declarations.setAll((List<CustomsDeclaration>) resp.getData());
    }

    private CustomsDeclaration fetchFullSelected() {
        CustomsDeclaration sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            UiAlerts.info("Выбор декларации", "Выберите декларацию в таблице.");
            return null;
        }
        Response r = ServerConnector.getInstance().send(CommandType.GET_DECLARATION_DETAILS, sel.getId());
        if (!r.isSuccess()) {
            UiAlerts.error("Ошибка", r.getMessage());
            return null;
        }
        return r.getDataAs(CustomsDeclaration.class);
    }

    private void openReadOnlyCard() {
        CustomsDeclaration full = fetchFullSelected();
        if (full != null) {
            new DeclarationEditorDialog(full, true).showAndWaitResult();
        }
    }

    private void openExportPreview() {
        CustomsDeclaration sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        Response r = ServerConnector.getInstance().send(CommandType.EXPORT_DECLARATION, sel.getId());
        if (!r.isSuccess()) UiAlerts.error("Ошибка", r.getMessage());
        else ExportPreviewDialog.show(r.getDataAs(ExportDocumentDto.class));
    }

    private void runKtsForSelected() {
        CustomsDeclaration full = fetchFullSelected();
        if (full == null) return;
        if (full.getStatus() != DeclarationStatus.SUBMITTED && full.getStatus() != DeclarationStatus.KT_ADJUSTED) {
            UiAlerts.error("Недопустимый статус",
                    "Проведение КТС разрешено только для деклараций, находящихся на таможенном контроле.");
            return;
        }
        if (KtsAdjustmentDialog.showAndApply(full)) {
            loadDeclarations();
        }
    }

    private void makeDecision(DeclarationStatus decisionStatus, String defaultTemplateComment) {
        CustomsDeclaration sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            UiAlerts.info("Выбор декларации", "Сначала выделите декларацию в списке.");
            return;
        }
        if (sel.getStatus() != DeclarationStatus.SUBMITTED && sel.getStatus() != DeclarationStatus.KT_ADJUSTED) {
            UiAlerts.error("Решение уже вынесено",
                    "Декларация имеет статус «" + sel.getStatus().getDisplayName() + "» и не ожидает решения инспектора.");
            return;
        }

        TextInputDialog dlg = new TextInputDialog(defaultTemplateComment);
        dlg.setTitle("Решение таможенного органа — " + decisionStatus.getDisplayName());
        dlg.setHeaderText("ДТ № " + sel.getRegistrationNumber() + "\nРешение: " + decisionStatus.getDisplayName());
        dlg.setContentText("Официальный комментарий / замечания:");
        dlg.getDialogPane().setPrefWidth(560);

        dlg.showAndWait().ifPresent(comment -> {
            InspectorDecisionDto dto = new InspectorDecisionDto(sel.getId(), decisionStatus, comment);
            Response resp = ServerConnector.getInstance().send(CommandType.MAKE_INSPECTOR_DECISION, dto);
            if (!resp.isSuccess()) {
                UiAlerts.error("Ошибка фиксации решения", resp.getMessage());
            } else {
                UiAlerts.info("Решение зарегистрировано", resp.getMessage());
                loadDeclarations();
            }
        });
    }
}
package by.bsuir.customs.client.ui.declarant;

import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.ui.SceneNavigator;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.DeclarationSearchFilter;
import by.bsuir.customs.common.dto.ExportDocumentDto;
import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.DeclarationStatusHistory;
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
 * Главное рабочее пространство специалиста по таможенному декларированию (Декларанта).
 */
public class DeclarantMainView extends BorderPane {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final ObservableList<CustomsDeclaration> declarations = FXCollections.observableArrayList();
    private TableView<CustomsDeclaration> declTable;

    private TextField regQueryField;
    private TextField cpQueryField;
    private ComboBox<ProcedureType> procFilterCombo;
    private ComboBox<DeclarationStatus> statusFilterCombo;
    private DatePicker dateFromPicker;
    private DatePicker dateToPicker;

    public DeclarantMainView() {
        setTop(SceneNavigator.createTopBar("АИС «Таможенные сборы и ДТ» — Рабочее место Декларанта"));

        Tab tabDeclarations = new Tab("Реестр таможенных деклараций", buildDeclarationsRegistry());
        Tab tabCatalogs = new Tab("Справочники организации (Контрагенты и Товары)", new ReferenceCatalogPane());
        TabPane mainTabs = new TabPane(tabDeclarations, tabCatalogs);
        mainTabs.getTabs().forEach(t -> t.setClosable(false));

        setCenter(mainTabs);
        loadDeclarations();
    }

    private VBox buildDeclarationsRegistry() {
        // Панель многокритериального поиска (Функция 2)
        regQueryField = new TextField();
        regQueryField.setPromptText("Рег. номер ДТ...");
        regQueryField.setPrefWidth(155);

        cpQueryField = new TextField();
        cpQueryField.setPromptText("Контрагент...");
        cpQueryField.setPrefWidth(155);

        procFilterCombo = new ComboBox<>();
        procFilterCombo.getItems().add(null);
        procFilterCombo.getItems().addAll(ProcedureType.values());
        procFilterCombo.setPromptText("Все процедуры");

        statusFilterCombo = new ComboBox<>();
        statusFilterCombo.getItems().add(null);
        statusFilterCombo.getItems().addAll(DeclarationStatus.values());
        statusFilterCombo.setPromptText("Все статусы");

        dateFromPicker = new DatePicker();
        dateFromPicker.setPromptText("Дата с");
        dateFromPicker.setPrefWidth(125);

        dateToPicker = new DatePicker();
        dateToPicker.setPromptText("Дата по");
        dateToPicker.setPrefWidth(125);

        Button searchBtn = new Button("Найти");
        searchBtn.getStyleClass().add("btn-primary");
        searchBtn.setOnAction(e -> loadDeclarations());

        Button resetBtn = new Button("Сбросить");
        resetBtn.getStyleClass().add("btn-secondary");
        resetBtn.setOnAction(e -> {
            regQueryField.clear();
            cpQueryField.clear();
            procFilterCombo.setValue(null);
            statusFilterCombo.setValue(null);
            dateFromPicker.setValue(null);
            dateToPicker.setValue(null);
            loadDeclarations();
        });

        HBox filterBar = new HBox(8, regQueryField, cpQueryField, procFilterCombo,
                statusFilterCombo, dateFromPicker, dateToPicker, searchBtn, resetBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card-pane");

        // Панель операций
        Button createBtn = new Button("+ Сформировать новую ДТ");
        createBtn.getStyleClass().add("btn-success");
        createBtn.setOnAction(e -> openDeclarationCard(null));

        Button openBtn = new Button("Открыть / Редактировать карточку ДТ");
        openBtn.getStyleClass().add("btn-primary");
        openBtn.setOnAction(e -> {
            CustomsDeclaration sel = declTable.getSelectionModel().getSelectedItem();
            if (sel != null) openExistingDeclaration(sel.getId());
        });

        Button exportBtn = new Button("Экспорт XML / Бланк ДТ");
        exportBtn.getStyleClass().add("btn-secondary");
        exportBtn.setOnAction(e -> exportSelected());

        Button historyBtn = new Button("История статусов");
        historyBtn.getStyleClass().add("btn-secondary");
        historyBtn.setOnAction(e -> showHistorySelected());

        Button deleteDraftBtn = new Button("Удалить черновик");
        deleteDraftBtn.getStyleClass().add("btn-danger");
        deleteDraftBtn.setOnAction(e -> deleteSelectedDraft());

        HBox actionsBar = new HBox(10, createBtn, openBtn, exportBtn, historyBtn, deleteDraftBtn);
        actionsBar.setAlignment(Pos.CENTER_LEFT);

        // Таблица деклараций
        declTable = new TableView<>(declarations);
        declTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(declTable, Priority.ALWAYS);

        TableColumn<CustomsDeclaration, String> cReg = new TableColumn<>("Рег. номер (Гр. А)");
        cReg.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRegistrationNumber()));

        TableColumn<CustomsDeclaration, String> cProc = new TableColumn<>("Процедура");
        cProc.setMaxWidth(105);
        cProc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProcedureType().getShortCode()));

        TableColumn<CustomsDeclaration, String> cStatus = new TableColumn<>("Статус ДТ");
        cStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDisplayName()));

        TableColumn<CustomsDeclaration, String> cParties = new TableColumn<>("Отправитель -> Получатель");
        cParties.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getConsignorName() + " -> " + c.getValue().getConsigneeName()));

        TableColumn<CustomsDeclaration, String> cCv = new TableColumn<>("Тамож. стоим., BYN");
        cCv.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalCustomsValueByn())));

        TableColumn<CustomsDeclaration, String> cFee = new TableColumn<>("Сборы, BYN");
        cFee.setMaxWidth(115);
        cFee.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalFeeByn())));

        TableColumn<CustomsDeclaration, String> cTot = new TableColumn<>("Всего платежей, BYN");
        cTot.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalPaymentsByn())));

        TableColumn<CustomsDeclaration, String> cDate = new TableColumn<>("Дата создания");
        cDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCreatedAt() != null ? c.getValue().getCreatedAt().format(DT_FMT) : ""));

        declTable.getColumns().addAll(cReg, cProc, cStatus, cParties, cCv, cFee, cTot, cDate);
        declTable.setRowFactory(tv -> {
            TableRow<CustomsDeclaration> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    openExistingDeclaration(row.getItem().getId());
                }
            });
            return row;
        });

        VBox container = new VBox(12, filterBar, actionsBar, declTable);
        container.setPadding(new Insets(14));
        return container;
    }

    @SuppressWarnings("unchecked")
    private void loadDeclarations() {
        DeclarationSearchFilter filter = new DeclarationSearchFilter(
                regQueryField.getText(),
                cpQueryField.getText(),
                procFilterCombo.getValue(),
                statusFilterCombo.getValue(),
                dateFromPicker.getValue(),
                dateToPicker.getValue()
        );
        Response resp = ServerConnector.getInstance().send(CommandType.SEARCH_DECLARATIONS, filter);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка загрузки реестра", resp.getMessage());
            return;
        }
        declarations.setAll((List<CustomsDeclaration>) resp.getData());
    }

    private void openExistingDeclaration(int id) {
        Response resp = ServerConnector.getInstance().send(CommandType.GET_DECLARATION_DETAILS, id);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка", resp.getMessage());
            return;
        }
        openDeclarationCard(resp.getDataAs(CustomsDeclaration.class));
    }

    private void openDeclarationCard(CustomsDeclaration declOrNull) {
        DeclarationEditorDialog dialog = new DeclarationEditorDialog(declOrNull, false);
        if (dialog.showAndWaitResult()) {
            loadDeclarations();
        }
    }

    private void exportSelected() {
        CustomsDeclaration sel = declTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        Response resp = ServerConnector.getInstance().send(CommandType.EXPORT_DECLARATION, sel.getId());
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка экспорта", resp.getMessage());
            return;
        }
        ExportPreviewDialog.show(resp.getDataAs(ExportDocumentDto.class));
    }

    @SuppressWarnings("unchecked")
    private void showHistorySelected() {
        CustomsDeclaration sel = declTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        Response resp = ServerConnector.getInstance().send(CommandType.GET_STATUS_HISTORY, sel.getId());
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка", resp.getMessage());
            return;
        }
        List<DeclarationStatusHistory> hist = (List<DeclarationStatusHistory>) resp.getData();
        List<String> lines = hist.stream()
                .map(h -> "[" + h.getChangedAt().format(DT_FMT) + "] "
                        + h.getNewStatus().getDisplayName() + " — " + h.getChangedByFullName()
                        + (h.getComment() != null ? ": " + h.getComment() : ""))
                .toList();
        UiAlerts.showValidationErrors("Хронология статусов ДТ " + sel.getRegistrationNumber(), lines);
    }

    private void deleteSelectedDraft() {
        CustomsDeclaration sel = declTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (sel.getStatus() != DeclarationStatus.DRAFT) {
            UiAlerts.error("Удаление запрещено", "Удалять можно только декларации в статусе «Черновик».");
            return;
        }
        if (UiAlerts.confirm("Удаление черновика", "Удалить черновик " + sel.getRegistrationNumber() + "?")) {
            Response r = ServerConnector.getInstance().send(CommandType.DELETE_DRAFT_DECLARATION, sel.getId());
            if (!r.isSuccess()) UiAlerts.error("Ошибка", r.getMessage());
            else loadDeclarations();
        }
    }
}
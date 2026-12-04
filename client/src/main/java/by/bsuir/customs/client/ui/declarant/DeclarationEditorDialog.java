package by.bsuir.customs.client.ui.declarant;

import by.bsuir.customs.client.network.ClientSession;
import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.ui.SceneNavigator;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.ExportDocumentDto;
import by.bsuir.customs.common.dto.ReferenceDataBundle;
import by.bsuir.customs.common.dto.ValidationResultDto;
import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.FeeUnitType;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.model.*;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Многовкладочная карточка таможенной декларации (Графы 1–54 и B).
 */
public class DeclarationEditorDialog {

    private final CustomsDeclaration workingCopy;
    private final boolean readOnly;
    private boolean savedOrSubmitted = false;

    // Поля Вкладки 1 (Шапка ДТ)
    private ComboBox<ProcedureType> procedureCombo;
    private ComboBox<Counterparty> consignorCombo;
    private ComboBox<Counterparty> consigneeCombo;
    private TextField tradingCountryField;
    private TextField dispatchCountryField;
    private TextField destinationCountryField;
    private ComboBox<String> incotermsCombo;
    private TextField transportInfoField;
    private TextField customsOfficeField;
    private TextField packagesField;
    private ComboBox<Currency> currencyCombo;
    private TextField transportCostsField;
    private ComboBox<CustomsFeeRate> escortRateCombo;
    private TextField escortHoursField;

    // Вкладка 2 (Товары)
    private final ObservableList<DeclarationItem> itemsList = FXCollections.observableArrayList();
    private TableView<DeclarationItem> itemsTable;

    // Вкладка 3 (Исчисленные платежи)
    private final ObservableList<AbstractCustomsPayment> paymentsList = FXCollections.observableArrayList();
    private Label lblTotalInvoice;
    private Label lblExchangeRate;
    private Label lblTotalCustomsValue;
    private Label lblTotalFees;
    private Label lblGrandTotal;

    public DeclarationEditorDialog(CustomsDeclaration initial, boolean forceReadOnly) {
        this.workingCopy = initial != null ? initial : createDefaultDraft();
        this.readOnly = forceReadOnly || !this.workingCopy.getStatus().isEditableByDeclarant();
        this.itemsList.setAll(this.workingCopy.getItems());
        this.paymentsList.setAll(this.workingCopy.getPayments());
    }

    public boolean showAndWaitResult() {
        Stage stage = new Stage();
        stage.initOwner(SceneNavigator.getPrimaryStage());
        stage.initModality(Modality.APPLICATION_MODAL);
        String regTitle = workingCopy.getRegistrationNumber() != null
                ? workingCopy.getRegistrationNumber()
                : "Новая декларация (Черновик)";
        stage.setTitle("Декларация на товары: " + regTitle + " [" + workingCopy.getStatus().getDisplayName() + "]");

        Tab tabHeader = new Tab("1. Общие сведения (Графы 1–29)", buildHeaderTab());
        Tab tabGoods = new Tab("2. Товарные позиции (Графы 31–45)", buildGoodsTab());
        Tab tabPayments = new Tab("3. Таможенные сборы и платежи (Графы 47, B)", buildPaymentsTab());
        TabPane tabPane = new TabPane(tabHeader, tabGoods, tabPayments);
        tabPane.getTabs().forEach(t -> t.setClosable(false));

        VBox topBanner = buildInspectorBannerIfPresent();

        HBox actionToolbar = buildBottomToolbar(stage);

        BorderPane root = new BorderPane();
        if (topBanner != null) {
            root.setTop(topBanner);
        }
        root.setCenter(tabPane);
        root.setBottom(actionToolbar);

        populateFieldsFromModel();
        refreshSummaryLabels();

        Scene scene = new Scene(root, 1140, 740);
        scene.getStylesheets().add(Objects.requireNonNull(
                SceneNavigator.class.getResource("/css/styles.css")).toExternalForm());
        stage.setScene(scene);
        stage.showAndWait();
        return savedOrSubmitted;
    }

    private VBox buildInspectorBannerIfPresent() {
        if (workingCopy.getInspectorComment() == null || workingCopy.getInspectorComment().isBlank()) {
            return null;
        }
        Label title = new Label("Отметка таможенного контроля (" + workingCopy.getStatus().getDisplayName() + "):");
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: #7f4f00;");
        Label body = new Label(workingCopy.getInspectorComment());
        body.setWrapText(true);
        VBox box = new VBox(4, title, body);
        box.setPadding(new Insets(10, 16, 10, 16));
        box.setStyle("-fx-background-color: #fff4db; -fx-border-color: #f0c36d; -fx-border-width: 0 0 1 0;");
        return box;
    }

    private ScrollPane buildHeaderTab() {
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(18));
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(25);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(25);
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(25);
        ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(25);
        grid.getColumnConstraints().addAll(c1, c2, c3, c4);

        procedureCombo = new ComboBox<>(FXCollections.observableArrayList(ProcedureType.values()));
        procedureCombo.setMaxWidth(Double.MAX_VALUE);

        customsOfficeField = new TextField();
        incotermsCombo = new ComboBox<>(FXCollections.observableArrayList("EXW", "FCA", "CPT", "CIP", "DAP", "CIF", "DDP"));
        incotermsCombo.setMaxWidth(Double.MAX_VALUE);
        packagesField = new TextField();

        consignorCombo = new ComboBox<>(FXCollections.observableArrayList(ref.counterparties()));
        consignorCombo.setMaxWidth(Double.MAX_VALUE);
        consigneeCombo = new ComboBox<>(FXCollections.observableArrayList(ref.counterparties()));
        consigneeCombo.setMaxWidth(Double.MAX_VALUE);

        // Автоподстановка кодов стран при выборе отправителя и получателя
        consignorCombo.setOnAction(e -> {
            Counterparty cp = consignorCombo.getValue();
            if (cp != null && !readOnly) {
                dispatchCountryField.setText(cp.getCountryCode());
                if (!cp.isResidentBy()) tradingCountryField.setText(cp.getCountryCode());
            }
        });
        consigneeCombo.setOnAction(e -> {
            Counterparty cp = consigneeCombo.getValue();
            if (cp != null && !readOnly) {
                destinationCountryField.setText(cp.getCountryCode());
                if (!cp.isResidentBy()) tradingCountryField.setText(cp.getCountryCode());
            }
        });

        tradingCountryField = new TextField();
        dispatchCountryField = new TextField();
        destinationCountryField = new TextField();
        transportInfoField = new TextField();

        currencyCombo = new ComboBox<>(FXCollections.observableArrayList(ref.currencies()));
        currencyCombo.setMaxWidth(Double.MAX_VALUE);
        transportCostsField = new TextField();

        List<CustomsFeeRate> escortRates = ref.feeRates().stream()
                .filter(r -> r.getUnitType() == FeeUnitType.PER_HOUR)
                .toList();
        escortRateCombo = new ComboBox<>(FXCollections.observableArrayList(escortRates));
        escortRateCombo.setPromptText("Без сопровождения");
        escortRateCombo.setMaxWidth(Double.MAX_VALUE);
        escortHoursField = new TextField("0");

        int r = 0;
        grid.add(labeled("Графа 1. Таможенная процедура:", procedureCombo), 0, r, 2, 1);
        grid.add(labeled("Графа 29. Таможенный орган оформления:", customsOfficeField), 2, r, 2, 1);
        r++;
        grid.add(labeled("Графа 2. Отправитель / Экспортёр:", consignorCombo), 0, r, 2, 1);
        grid.add(labeled("Графа 8. Получатель / Импортёр:", consigneeCombo), 2, r, 2, 1);
        r++;
        grid.add(labeled("Графа 11. Торгующая страна (ISO-2):", tradingCountryField), 0, r);
        grid.add(labeled("Графа 15. Страна отправления (ISO-2):", dispatchCountryField), 1, r);
        grid.add(labeled("Графа 17. Страна назначения (ISO-2):", destinationCountryField), 2, r);
        grid.add(labeled("Графа 6. Грузовых мест:", packagesField), 3, r);
        r++;
        grid.add(labeled("Графа 20. Условия поставки Инкотермс:", incotermsCombo), 0, r);
        grid.add(labeled("Графы 18/21. Транспорт на границе:", transportInfoField), 1, r);
        grid.add(labeled("Графа 22. Валюта контракта:", currencyCombo), 2, r);
        grid.add(labeled("Транспортные расходы до границы (в валюте):", transportCostsField), 3, r);
        r++;
        grid.add(labeled("Таможенное сопровождение (для ТР 80):", escortRateCombo), 0, r, 2, 1);
        grid.add(labeled("Часов сопровождения (для сбора 1020):", escortHoursField), 2, r);

        if (readOnly) {
            grid.getChildren().forEach(node -> node.setDisable(true));
        }

        ScrollPane sp = new ScrollPane(grid);
        sp.setFitToWidth(true);
        return sp;
    }

    private VBox buildGoodsTab() {
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();

        itemsTable = new TableView<>(itemsList);
        itemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(itemsTable, Priority.ALWAYS);

        TableColumn<DeclarationItem, String> colNum = new TableColumn<>("№ (Гр.32)");
        colNum.setMaxWidth(80);
        colNum.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getItemNumber())));

        TableColumn<DeclarationItem, String> colTnved = new TableColumn<>("Код ТН ВЭД (Гр.33)");
        colTnved.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTnvedCode()));

        TableColumn<DeclarationItem, String> colDesc = new TableColumn<>("Наименование товара (Гр.31)");
        colDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));

        TableColumn<DeclarationItem, String> colQty = new TableColumn<>("Кол-во (Гр.41)");
        colQty.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getQuantity() + " " + c.getValue().getUnitName()));

        TableColumn<DeclarationItem, String> colWeights = new TableColumn<>("Брутто / Нетто, кг (Гр.35/38)");
        colWeights.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getGrossWeightKg() + " / " + c.getValue().getNetWeightKg()));

        TableColumn<DeclarationItem, String> colInv = new TableColumn<>("Цена в вал. (Гр.42)");
        colInv.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getInvoiceValueCurrency())));

        TableColumn<DeclarationItem, String> colTrans = new TableColumn<>("Доля трансп. (BYN)");
        colTrans.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getAllocatedTransportByn())));

        TableColumn<DeclarationItem, String> colCv = new TableColumn<>("Тамож. стоим. BYN (Гр.45)");
        colCv.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCustomsValueByn())));

        itemsTable.getColumns().addAll(colNum, colTnved, colDesc, colQty, colWeights, colInv, colTrans, colCv);

        HBox addBar = new HBox(10);
        addBar.setAlignment(Pos.CENTER_LEFT);

        ComboBox<OrganizationProduct> catalogCombo = new ComboBox<>(FXCollections.observableArrayList(ref.products()));
        catalogCombo.setPromptText("Подставить из каталога товаров организации...");
        catalogCombo.setPrefWidth(340);

        TextField qtyInput = new TextField("10");
        qtyInput.setPrefWidth(80);
        qtyInput.setPromptText("Кол-во");

        Button addFromCatalogBtn = new Button("+ Добавить из каталога");
        addFromCatalogBtn.getStyleClass().add("btn-primary");
        addFromCatalogBtn.setOnAction(e -> {
            OrganizationProduct p = catalogCombo.getValue();
            if (p == null) {
                UiAlerts.error("Выбор товара", "Сначала выберите товар в выпадающем списке каталога.");
                return;
            }
            try {
                BigDecimal qty = new BigDecimal(qtyInput.getText().trim());
                DeclarationItem item = new DeclarationItem();
                item.setItemNumber(itemsList.size() + 1);
                item.setProductId(p.getId());
                item.setTnvedCode(p.getTnvedCode());
                item.setDescription(p.getCommercialName());
                item.setOriginCountryCode(p.getOriginCountryCode());
                item.setQuantity(qty);
                item.setUnitName(p.getUnitName());
                item.setGrossWeightKg(p.getDefaultGrossWeightKg().multiply(qty));
                item.setNetWeightKg(p.getDefaultNetWeightKg().multiply(qty));
                item.setInvoiceValueCurrency(p.getDefaultUnitPrice().multiply(qty));
                item.setCommercialDocNumber("INV-2026/AUTO");
                itemsList.add(item);
            } catch (NumberFormatException ex) {
                UiAlerts.error("Ошибка ввода", "Введите корректное числовое количество.");
            }
        });

        Button addManualBtn = new Button("+ Добавить позицию вручную...");
        addManualBtn.getStyleClass().add("btn-secondary");
        addManualBtn.setOnAction(e -> showManualItemDialog(null));

        Button editItemBtn = new Button("Изменить");
        editItemBtn.getStyleClass().add("btn-secondary");
        editItemBtn.setOnAction(e -> {
            DeclarationItem selected = itemsTable.getSelectionModel().getSelectedItem();
            if (selected != null) showManualItemDialog(selected);
        });

        Button removeItemBtn = new Button("Удалить позицию");
        removeItemBtn.getStyleClass().add("btn-danger");
        removeItemBtn.setOnAction(e -> {
            DeclarationItem selected = itemsTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                itemsList.remove(selected);
                for (int i = 0; i < itemsList.size(); i++) {
                    itemsList.get(i).setItemNumber(i + 1);
                }
            }
        });

        addBar.getChildren().addAll(new Label("Каталог:"), catalogCombo, new Label("Кол-во:"), qtyInput,
                addFromCatalogBtn, addManualBtn, editItemBtn, removeItemBtn);
        if (readOnly) {
            addBar.setDisable(true);
        }

        VBox box = new VBox(12, addBar, itemsTable);
        box.setPadding(new Insets(14));
        return box;
    }

    private VBox buildPaymentsTab() {
        TableView<AbstractCustomsPayment> payTable = new TableView<>(paymentsList);
        payTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(payTable, Priority.ALWAYS);

        TableColumn<AbstractCustomsPayment, String> cItem = new TableColumn<>("Товар");
        cItem.setMaxWidth(110);
        cItem.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getItemNumber() != null ? "Товар №" + c.getValue().getItemNumber() : "Общий по ДТ"));

        TableColumn<AbstractCustomsPayment, String> cCode = new TableColumn<>("Код вида (Гр.47)");
        cCode.setMaxWidth(130);
        cCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentTypeCode()));

        TableColumn<AbstractCustomsPayment, String> cName = new TableColumn<>("Наименование таможенного сбора / платежа");
        cName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentName()));

        TableColumn<AbstractCustomsPayment, String> cBase = new TableColumn<>("Основа начисления");
        cBase.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTaxBase())));

        TableColumn<AbstractCustomsPayment, String> cRate = new TableColumn<>("Ставка");
        cRate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRateDescription()));

        TableColumn<AbstractCustomsPayment, String> cAmt = new TableColumn<>("Сумма к уплате, BYN");
        cAmt.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getAmountByn())));

        payTable.getColumns().addAll(cItem, cCode, cName, cBase, cRate, cAmt);

        lblTotalInvoice = new Label();
        lblExchangeRate = new Label();
        lblTotalCustomsValue = new Label();
        lblTotalFees = new Label();
        lblGrandTotal = new Label();
        lblGrandTotal.getStyleClass().add("summary-amount");

        GridPane summaryGrid = new GridPane();
        summaryGrid.getStyleClass().add("summary-box");
        summaryGrid.setHgap(28);
        summaryGrid.setVgap(6);
        summaryGrid.add(lblTotalInvoice, 0, 0);
        summaryGrid.add(lblExchangeRate, 1, 0);
        summaryGrid.add(lblTotalCustomsValue, 2, 0);
        summaryGrid.add(lblTotalFees, 0, 1, 2, 1);
        summaryGrid.add(lblGrandTotal, 2, 1);

        VBox box = new VBox(12, summaryGrid, payTable);
        box.setPadding(new Insets(14));
        return box;
    }

    private HBox buildBottomToolbar(Stage stage) {
        Button calcBtn = new Button("Рассчитать сборы и платежи");
        calcBtn.getStyleClass().add("btn-secondary");
        calcBtn.setOnAction(e -> onCalculatePreview());

        Button flkBtn = new Button("Проверить ФЛК");
        flkBtn.getStyleClass().add("btn-warning");
        flkBtn.setOnAction(e -> onValidateFlk());

        Button saveDraftBtn = new Button("Сохранить черновик");
        saveDraftBtn.getStyleClass().add("btn-primary");
        saveDraftBtn.setOnAction(e -> onSaveDraft(stage));

        Button submitBtn = new Button("Подать декларацию в таможню");
        submitBtn.getStyleClass().add("btn-success");
        submitBtn.setOnAction(e -> onSubmitDeclaration(stage));

        Button exportBtn = new Button("Экспорт XML / Бланк печати");
        exportBtn.getStyleClass().add("btn-secondary");
        exportBtn.setDisable(workingCopy.getId() == null);
        exportBtn.setOnAction(e -> onExport());

        if (readOnly) {
            calcBtn.setDisable(true);
            flkBtn.setDisable(true);
            saveDraftBtn.setDisable(true);
            submitBtn.setDisable(true);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button("Закрыть");
        closeBtn.getStyleClass().add("btn-secondary");
        closeBtn.setOnAction(e -> stage.close());

        HBox bar = new HBox(10, calcBtn, flkBtn, saveDraftBtn, submitBtn, exportBtn, spacer, closeBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 16, 12, 16));
        bar.setStyle("-fx-background-color: #e9eef5; -fx-border-color: #cfd8e3; -fx-border-width: 1 0 0 0;");
        return bar;
    }

    private void onCalculatePreview() {
        if (!collectFormIntoModel()) return;
        Response resp = ServerConnector.getInstance().send(CommandType.CALCULATE_PREVIEW, workingCopy);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка расчёта", resp.getMessage());
            return;
        }
        applyUpdatedModel(resp.getDataAs(CustomsDeclaration.class));
        UiAlerts.info("Расчёт выполнен",
                "Таможенная стоимость (Гр.12): " + workingCopy.getTotalCustomsValueByn() + " BYN\n" +
                        "Таможенные сборы (1010/1020): " + workingCopy.getTotalFeeByn() + " BYN\n" +
                        "Всего платежей к уплате: " + workingCopy.getTotalPaymentsByn() + " BYN");
    }

    private void onValidateFlk() {
        if (!collectFormIntoModel()) return;
        Response resp = ServerConnector.getInstance().send(CommandType.VALIDATE_DECLARATION, workingCopy);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка проверки ФЛК", resp.getMessage());
            return;
        }
        ValidationResultDto res = resp.getDataAs(ValidationResultDto.class);
        if (res.valid()) {
            UiAlerts.info("Форматно-логический контроль", "Проверка пройдена успешно! Нарушений по графам ДТ не обнаружено.");
        } else {
            UiAlerts.showValidationErrors("Выявлены ошибки заполнения граф декларации (" + res.errors().size() + "):", res.errors());
        }
    }

    private void onSaveDraft(Stage stage) {
        if (!collectFormIntoModel()) return;
        Response resp = ServerConnector.getInstance().send(CommandType.SAVE_DECLARATION_DRAFT, workingCopy);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка сохранения", resp.getMessage());
            return;
        }
        applyUpdatedModel(resp.getDataAs(CustomsDeclaration.class));
        savedOrSubmitted = true;
        UiAlerts.info("Сохранено", "Черновик декларации сохранён под номером " + workingCopy.getRegistrationNumber());
    }

    @SuppressWarnings("unchecked")
    private void onSubmitDeclaration(Stage stage) {
        if (!collectFormIntoModel()) return;
        if (!UiAlerts.confirm("Подача декларации на контроль",
                "Отправить декларацию на таможенный контроль? После подачи редактирование будет заблокировано.")) {
            return;
        }
        Response resp = ServerConnector.getInstance().send(CommandType.SUBMIT_DECLARATION, workingCopy);
        if (!resp.isSuccess()) {
            if (resp.getData() instanceof List<?> rawList && !rawList.isEmpty()) {
                UiAlerts.showValidationErrors(resp.getMessage(), (List<String>) rawList);
            } else {
                UiAlerts.error("Отказ в приёме декларации", resp.getMessage());
            }
            return;
        }
        applyUpdatedModel(resp.getDataAs(CustomsDeclaration.class));
        savedOrSubmitted = true;
        UiAlerts.info("Декларация подана", "Присвоен статус «Подана на контроль».\nРег. номер: " + workingCopy.getRegistrationNumber());
        stage.close();
    }

    private void onExport() {
        if (workingCopy.getId() == null) return;
        Response resp = ServerConnector.getInstance().send(CommandType.EXPORT_DECLARATION, workingCopy.getId());
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка экспорта", resp.getMessage());
            return;
        }
        ExportPreviewDialog.show(resp.getDataAs(ExportDocumentDto.class));
    }

    private void showManualItemDialog(DeclarationItem existingOrNull) {
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();
        Dialog<DeclarationItem> dlg = new Dialog<>();
        dlg.setTitle(existingOrNull == null ? "Добавление товарной позиции" : "Редактирование товарной позиции");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<TnvedCode> tnvedBox = new ComboBox<>(FXCollections.observableArrayList(ref.tnvedCodes()));
        tnvedBox.setMaxWidth(Double.MAX_VALUE);
        TextField descF = new TextField();
        TextField originF = new TextField("DE");
        TextField qtyF = new TextField("10");
        TextField unitF = new TextField("ШТ");
        TextField grossF = new TextField("100.000");
        TextField netF = new TextField("95.000");
        TextField invF = new TextField("1000.00");
        TextField docF = new TextField("INV-2026/01");

        if (existingOrNull != null) {
            ref.tnvedCodes().stream()
                    .filter(t -> t.getCode().equals(existingOrNull.getTnvedCode()))
                    .findFirst().ifPresent(tnvedBox::setValue);
            descF.setText(existingOrNull.getDescription());
            originF.setText(existingOrNull.getOriginCountryCode());
            qtyF.setText(String.valueOf(existingOrNull.getQuantity()));
            unitF.setText(existingOrNull.getUnitName());
            grossF.setText(String.valueOf(existingOrNull.getGrossWeightKg()));
            netF.setText(String.valueOf(existingOrNull.getNetWeightKg()));
            invF.setText(String.valueOf(existingOrNull.getInvoiceValueCurrency()));
            docF.setText(existingOrNull.getCommercialDocNumber() != null ? existingOrNull.getCommercialDocNumber() : "");
        } else if (!ref.tnvedCodes().isEmpty()) {
            tnvedBox.setValue(ref.tnvedCodes().getFirst());
            descF.setText(ref.tnvedCodes().getFirst().getName());
        }

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(8); gp.setPrefWidth(520);
        gp.addRow(0, new Label("Графа 33 (ТН ВЭД):"), tnvedBox);
        gp.addRow(1, new Label("Графа 31 (Описание):"), descF);
        gp.addRow(2, new Label("Графа 34 (Страна ISO-2):"), originF);
        gp.addRow(3, new Label("Графа 41 (Количество):"), qtyF);
        gp.addRow(4, new Label("Ед. измерения:"), unitF);
        gp.addRow(5, new Label("Графа 35 (Вес брутто, кг):"), grossF);
        gp.addRow(6, new Label("Графа 38 (Вес нетто, кг):"), netF);
        gp.addRow(7, new Label("Графа 42 (Цена в валюте):"), invF);
        gp.addRow(8, new Label("Графа 44 (№ инвойса):"), docF);
        dlg.getDialogPane().setContent(gp);

        dlg.setResultConverter(btn -> {
            if (btn != ButtonType.OK || tnvedBox.getValue() == null) return null;
            try {
                DeclarationItem item = existingOrNull != null ? existingOrNull : new DeclarationItem();
                if (existingOrNull == null) item.setItemNumber(itemsList.size() + 1);
                item.setTnvedCode(tnvedBox.getValue().getCode());
                item.setDescription(descF.getText().trim());
                item.setOriginCountryCode(originF.getText().trim().toUpperCase());
                item.setQuantity(new BigDecimal(qtyF.getText().trim()));
                item.setUnitName(unitF.getText().trim().toUpperCase());
                item.setGrossWeightKg(new BigDecimal(grossF.getText().trim()));
                item.setNetWeightKg(new BigDecimal(netF.getText().trim()));
                item.setInvoiceValueCurrency(new BigDecimal(invF.getText().trim()));
                item.setCommercialDocNumber(docF.getText().trim());
                return item;
            } catch (Exception ex) {
                UiAlerts.error("Ошибка ввода числа", "Проверьте числовые поля веса, цены и количества.");
                return null;
            }
        });

        dlg.showAndWait().ifPresent(res -> {
            if (existingOrNull == null) {
                itemsList.add(res);
            } else {
                itemsTable.refresh();
            }
        });
    }

    private void populateFieldsFromModel() {
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();
        procedureCombo.setValue(workingCopy.getProcedureType());
        customsOfficeField.setText(workingCopy.getCustomsOfficeCode());
        incotermsCombo.setValue(workingCopy.getIncotermsCode());
        packagesField.setText(String.valueOf(workingCopy.getTotalPackages()));
        tradingCountryField.setText(workingCopy.getTradingCountryCode() != null ? workingCopy.getTradingCountryCode() : "DE");
        dispatchCountryField.setText(workingCopy.getDispatchCountryCode() != null ? workingCopy.getDispatchCountryCode() : "DE");
        destinationCountryField.setText(workingCopy.getDestinationCountryCode() != null ? workingCopy.getDestinationCountryCode() : "BY");
        transportInfoField.setText(workingCopy.getTransportInfo());
        transportCostsField.setText(String.valueOf(workingCopy.getTransportCostsCurrency()));
        escortHoursField.setText(String.valueOf(workingCopy.getEscortHours()));

        ref.counterparties().stream().filter(c -> c.getId().equals(workingCopy.getConsignorId()))
                .findFirst().ifPresent(consignorCombo::setValue);
        ref.counterparties().stream().filter(c -> c.getId().equals(workingCopy.getConsigneeId()))
                .findFirst().ifPresent(consigneeCombo::setValue);
        ref.currencies().stream().filter(c -> c.getCode().equals(workingCopy.getContractCurrencyCode()))
                .findFirst().ifPresent(currencyCombo::setValue);
        if (workingCopy.getEscortFeeRateId() != null) {
            ref.feeRates().stream().filter(r -> r.getId().equals(workingCopy.getEscortFeeRateId()))
                    .findFirst().ifPresent(escortRateCombo::setValue);
        }
    }

    private boolean collectFormIntoModel() {
        try {
            if (consignorCombo.getValue() == null || consigneeCombo.getValue() == null) {
                UiAlerts.error("Заполнение шапки", "Выберите Отправителя (Графа 2) и Получателя (Графа 8).");
                return false;
            }
            if (currencyCombo.getValue() == null) {
                UiAlerts.error("Заполнение шапки", "Выберите валюту контракта (Графа 22).");
                return false;
            }
            workingCopy.setProcedureType(procedureCombo.getValue());
            workingCopy.setCustomsOfficeCode(customsOfficeField.getText().trim());
            workingCopy.setConsignorId(consignorCombo.getValue().getId());
            workingCopy.setConsigneeId(consigneeCombo.getValue().getId());
            workingCopy.setTradingCountryCode(tradingCountryField.getText().trim().toUpperCase());
            workingCopy.setDispatchCountryCode(dispatchCountryField.getText().trim().toUpperCase());
            workingCopy.setDestinationCountryCode(destinationCountryField.getText().trim().toUpperCase());
            workingCopy.setIncotermsCode(incotermsCombo.getValue());
            workingCopy.setTransportInfo(transportInfoField.getText().trim());
            workingCopy.setTotalPackages(Integer.parseInt(packagesField.getText().trim()));
            workingCopy.setContractCurrencyCode(currencyCombo.getValue().getCode());
            workingCopy.setTransportCostsCurrency(new BigDecimal(transportCostsField.getText().trim()));
            workingCopy.setEscortFeeRateId(escortRateCombo.getValue() != null ? escortRateCombo.getValue().getId() : null);
            workingCopy.setEscortHours(Integer.parseInt(escortHoursField.getText().trim()));
            workingCopy.setItems(new ArrayList<>(itemsList));
            return true;
        } catch (NumberFormatException e) {
            UiAlerts.error("Некорректный формат числа",
                    "Проверьте числовые поля: количество мест, транспортные расходы и часы сопровождения.");
            return false;
        }
    }

    private void applyUpdatedModel(CustomsDeclaration updated) {
        workingCopy.setId(updated.getId());
        workingCopy.setRegistrationNumber(updated.getRegistrationNumber());
        workingCopy.setStatus(updated.getStatus());
        workingCopy.setAppliedExchangeRate(updated.getAppliedExchangeRate());
        workingCopy.setTotalInvoiceAmount(updated.getTotalInvoiceAmount());
        workingCopy.setTotalCustomsValueByn(updated.getTotalCustomsValueByn());
        workingCopy.setTotalFeeByn(updated.getTotalFeeByn());
        workingCopy.setTotalPaymentsByn(updated.getTotalPaymentsByn());
        workingCopy.setItems(updated.getItems());
        workingCopy.setPayments(updated.getPayments());

        itemsList.setAll(updated.getItems());
        paymentsList.setAll(updated.getPayments());
        itemsTable.refresh();
        refreshSummaryLabels();
    }

    private void refreshSummaryLabels() {
        lblTotalInvoice.setText("Фактурная стоимость (Гр.22): " + workingCopy.getTotalInvoiceAmount()
                + " " + workingCopy.getContractCurrencyCode());
        lblExchangeRate.setText("Курс НБ РБ (Гр.23): " + workingCopy.getAppliedExchangeRate());
        lblTotalCustomsValue.setText("Общая таможенная стоимость (Гр.12): " + workingCopy.getTotalCustomsValueByn() + " BYN");
        lblTotalFees.setText("Величина таможенных сборов (1010/1020): " + workingCopy.getTotalFeeByn() + " BYN");
        lblGrandTotal.setText("ИТОГО К УПЛАТЕ (Гр. B): " + workingCopy.getTotalPaymentsByn() + " BYN");
    }

    private CustomsDeclaration createDefaultDraft() {
        CustomsDeclaration d = new CustomsDeclaration();
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();
        if (ref != null && ref.counterparties().size() >= 2) {
            Counterparty foreign = ref.counterparties().stream().filter(c -> !c.isResidentBy()).findFirst()
                    .orElse(ref.counterparties().get(0));
            Counterparty resident = ref.counterparties().stream().filter(Counterparty::isResidentBy).findFirst()
                    .orElse(ref.counterparties().get(1));
            d.setConsignorId(foreign.getId());
            d.setConsigneeId(resident.getId());
            d.setTradingCountryCode(foreign.getCountryCode());
            d.setDispatchCountryCode(foreign.getCountryCode());
            d.setDestinationCountryCode(resident.getCountryCode());
        }
        return d;
    }

    private VBox labeled(String text, Control field) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        return new VBox(4, l, field);
    }
}
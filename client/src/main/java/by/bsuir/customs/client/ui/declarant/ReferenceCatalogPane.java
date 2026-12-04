package by.bsuir.customs.client.ui.declarant;

import by.bsuir.customs.client.network.ClientSession;
import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.ReferenceDataBundle;
import by.bsuir.customs.common.model.Counterparty;
import by.bsuir.customs.common.model.Currency;
import by.bsuir.customs.common.model.OrganizationProduct;
import by.bsuir.customs.common.model.TnvedCode;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

/**
 * Управление справочниками контрагентов и номенклатуры товаров организации.
 */
public class ReferenceCatalogPane extends SplitPane {

    private final ObservableList<Counterparty> counterparties = FXCollections.observableArrayList();
    private final ObservableList<OrganizationProduct> products = FXCollections.observableArrayList();

    public ReferenceCatalogPane() {
        setPadding(new Insets(12));
        getItems().addAll(buildCounterpartiesBox(), buildProductsBox());
        setDividerPositions(0.46);
        reloadFromSession();
    }

    public void reloadFromSession() {
        ClientSession.getInstance().refreshReferenceData();
        ReferenceDataBundle bundle = ClientSession.getInstance().getReferenceData();
        if (bundle != null) {
            counterparties.setAll(bundle.counterparties());
            products.setAll(bundle.products());
        }
    }

    private VBox buildCounterpartiesBox() {
        Label header = new Label("Справочник контрагентов (участники ВЭД)");
        header.getStyleClass().add("section-header");

        TableView<Counterparty> table = new TableView<>(counterparties);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Counterparty, String> cTax = new TableColumn<>("УНП / Tax ID");
        cTax.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTaxId()));

        TableColumn<Counterparty, String> cName = new TableColumn<>("Организация");
        cName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        TableColumn<Counterparty, String> cCountry = new TableColumn<>("Страна");
        cCountry.setMaxWidth(80);
        cCountry.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCountryCode()));

        table.getColumns().addAll(cTax, cName, cCountry);

        Button addBtn = new Button("+ Новый контрагент");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> editCounterparty(null));

        Button editBtn = new Button("Изменить");
        editBtn.getStyleClass().add("btn-secondary");
        editBtn.setOnAction(e -> {
            Counterparty sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) editCounterparty(sel);
        });

        Button delBtn = new Button("Удалить");
        delBtn.getStyleClass().add("btn-danger");
        delBtn.setOnAction(e -> {
            Counterparty sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && UiAlerts.confirm("Удаление", "Удалить контрагента " + sel.getName() + "?")) {
                Response r = ServerConnector.getInstance().send(CommandType.DELETE_COUNTERPARTY, sel.getId());
                if (!r.isSuccess()) UiAlerts.error("Ошибка", r.getMessage());
                else reloadFromSession();
            }
        });

        VBox box = new VBox(10, header, new HBox(8, addBtn, editBtn, delBtn), table);
        box.getStyleClass().add("card-pane");
        return box;
    }

    private VBox buildProductsBox() {
        Label header = new Label("Каталог товаров организации (для автозаполнения ДТ)");
        header.getStyleClass().add("section-header");

        TableView<OrganizationProduct> table = new TableView<>(products);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<OrganizationProduct, String> cSku = new TableColumn<>("Артикул");
        cSku.setMaxWidth(110);
        cSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSkuArticle()));

        TableColumn<OrganizationProduct, String> cName = new TableColumn<>("Наименование товара");
        cName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCommercialName()));

        TableColumn<OrganizationProduct, String> cTnved = new TableColumn<>("Код ТН ВЭД");
        cTnved.setMaxWidth(120);
        cTnved.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTnvedCode()));

        TableColumn<OrganizationProduct, String> cPrice = new TableColumn<>("Цена за ед.");
        cPrice.setMaxWidth(120);
        cPrice.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDefaultUnitPrice() + " " + c.getValue().getDefaultCurrencyCode()));

        table.getColumns().addAll(cSku, cName, cTnved, cPrice);

        Button addBtn = new Button("+ Новый товар");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> editProduct(null));

        Button editBtn = new Button("Изменить");
        editBtn.getStyleClass().add("btn-secondary");
        editBtn.setOnAction(e -> {
            OrganizationProduct sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) editProduct(sel);
        });

        Button delBtn = new Button("Удалить");
        delBtn.getStyleClass().add("btn-danger");
        delBtn.setOnAction(e -> {
            OrganizationProduct sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && UiAlerts.confirm("Удаление", "Удалить товар " + sel.getCommercialName() + "?")) {
                Response r = ServerConnector.getInstance().send(CommandType.DELETE_PRODUCT, sel.getId());
                if (!r.isSuccess()) UiAlerts.error("Ошибка", r.getMessage());
                else reloadFromSession();
            }
        });

        VBox box = new VBox(10, header, new HBox(8, addBtn, editBtn, delBtn), table);
        box.getStyleClass().add("card-pane");
        return box;
    }

    private void editCounterparty(Counterparty existing) {
        Dialog<Counterparty> dlg = new Dialog<>();
        dlg.setTitle(existing == null ? "Новый контрагент" : "Редактирование контрагента");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField taxF = new TextField(existing != null ? existing.getTaxId() : "");
        TextField nameF = new TextField(existing != null ? existing.getName() : "");
        TextField countryF = new TextField(existing != null ? existing.getCountryCode() : "BY");
        TextField addrF = new TextField(existing != null ? existing.getAddress() : "");
        CheckBox residentBox = new CheckBox("Резидент Республики Беларусь");
        residentBox.setSelected(existing == null || existing.isResidentBy());

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(8); gp.setPrefWidth(440);
        gp.addRow(0, new Label("УНП / Tax ID:"), taxF);
        gp.addRow(1, new Label("Наименование:"), nameF);
        gp.addRow(2, new Label("Код страны (ISO-2):"), countryF);
        gp.addRow(3, new Label("Юридический адрес:"), addrF);
        gp.add(residentBox, 1, 4);
        dlg.getDialogPane().setContent(gp);

        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK) return null;
            Counterparty cp = existing != null ? existing : new Counterparty();
            cp.setTaxId(taxF.getText().trim());
            cp.setName(nameF.getText().trim());
            cp.setCountryCode(countryF.getText().trim().toUpperCase());
            cp.setAddress(addrF.getText().trim());
            cp.setResidentBy(residentBox.isSelected());
            return cp;
        });

        dlg.showAndWait().ifPresent(cp -> {
            Response r = ServerConnector.getInstance().send(CommandType.SAVE_COUNTERPARTY, cp);
            if (!r.isSuccess()) UiAlerts.error("Ошибка сохранения", r.getMessage());
            else reloadFromSession();
        });
    }

    private void editProduct(OrganizationProduct existing) {
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();
        Dialog<OrganizationProduct> dlg = new Dialog<>();
        dlg.setTitle(existing == null ? "Новый товар каталога" : "Редактирование товара");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField skuF = new TextField(existing != null ? existing.getSkuArticle() : "");
        TextField nameF = new TextField(existing != null ? existing.getCommercialName() : "");
        ComboBox<TnvedCode> tnvedBox = new ComboBox<>(FXCollections.observableArrayList(ref.tnvedCodes()));
        ComboBox<Currency> currBox = new ComboBox<>(FXCollections.observableArrayList(ref.currencies()));
        TextField originF = new TextField(existing != null ? existing.getOriginCountryCode() : "DE");
        TextField unitF = new TextField(existing != null ? existing.getUnitName() : "ШТ");
        TextField grossF = new TextField(existing != null ? String.valueOf(existing.getDefaultGrossWeightKg()) : "5.000");
        TextField netF = new TextField(existing != null ? String.valueOf(existing.getDefaultNetWeightKg()) : "4.500");
        TextField priceF = new TextField(existing != null ? String.valueOf(existing.getDefaultUnitPrice()) : "100.00");

        if (existing != null) {
            ref.tnvedCodes().stream().filter(t -> t.getCode().equals(existing.getTnvedCode())).findFirst().ifPresent(tnvedBox::setValue);
            ref.currencies().stream().filter(c -> c.getCode().equals(existing.getDefaultCurrencyCode())).findFirst().ifPresent(currBox::setValue);
        } else {
            if (!ref.tnvedCodes().isEmpty()) tnvedBox.setValue(ref.tnvedCodes().getFirst());
            ref.currencies().stream().filter(c -> "EUR".equals(c.getCode())).findFirst().ifPresent(currBox::setValue);
        }

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(8); gp.setPrefWidth(480);
        gp.addRow(0, new Label("Артикул SKU:"), skuF);
        gp.addRow(1, new Label("Коммерческое имя:"), nameF);
        gp.addRow(2, new Label("Код ТН ВЭД:"), tnvedBox);
        gp.addRow(3, new Label("Страна происх. (ISO-2):"), originF);
        gp.addRow(4, new Label("Ед. измерения:"), unitF);
        gp.addRow(5, new Label("Вес брутто 1 ед. (кг):"), grossF);
        gp.addRow(6, new Label("Вес нетто 1 ед. (кг):"), netF);
        gp.addRow(7, new Label("Цена за 1 ед.:"), priceF);
        gp.addRow(8, new Label("Валюта цены:"), currBox);
        dlg.getDialogPane().setContent(gp);

        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK || tnvedBox.getValue() == null || currBox.getValue() == null) return null;
            try {
                OrganizationProduct p = existing != null ? existing : new OrganizationProduct();
                p.setSkuArticle(skuF.getText().trim());
                p.setCommercialName(nameF.getText().trim());
                p.setTnvedCode(tnvedBox.getValue().getCode());
                p.setOriginCountryCode(originF.getText().trim().toUpperCase());
                p.setUnitName(unitF.getText().trim().toUpperCase());
                p.setDefaultGrossWeightKg(new BigDecimal(grossF.getText().trim()));
                p.setDefaultNetWeightKg(new BigDecimal(netF.getText().trim()));
                p.setDefaultUnitPrice(new BigDecimal(priceF.getText().trim()));
                p.setDefaultCurrencyCode(currBox.getValue().getCode());
                return p;
            } catch (Exception ex) {
                UiAlerts.error("Ошибка ввода", "Проверьте числовые значения веса и цены.");
                return null;
            }
        });

        dlg.showAndWait().ifPresent(prod -> {
            Response r = ServerConnector.getInstance().send(CommandType.SAVE_PRODUCT, prod);
            if (!r.isSuccess()) UiAlerts.error("Ошибка сохранения", r.getMessage());
            else reloadFromSession();
        });
    }
}
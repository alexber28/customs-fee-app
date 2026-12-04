package by.bsuir.customs.client.ui.admin;

import by.bsuir.customs.client.network.ClientSession;
import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.ui.SceneNavigator;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.ReferenceDataBundle;
import by.bsuir.customs.common.dto.UserManageRequestDto;
import by.bsuir.customs.common.enums.Role;
import by.bsuir.customs.common.model.Currency;
import by.bsuir.customs.common.model.CustomsFeeRate;
import by.bsuir.customs.common.model.DeclarationStatusHistory;
import by.bsuir.customs.common.model.User;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Главное рабочее пространство Администратора системы (управление пользователями, курсами, ставками сборов и отчётами).
 */
public class AdminMainView extends BorderPane {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final ObservableList<Currency> currencies = FXCollections.observableArrayList();
    private final ObservableList<CustomsFeeRate> feeRates = FXCollections.observableArrayList();
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<DeclarationStatusHistory> auditHistory = FXCollections.observableArrayList();

    public AdminMainView() {
        setTop(SceneNavigator.createTopBar("АИС «Таможенные сборы и ДТ» — Панель Администратора системы"));

        Tab tabRates = new Tab("Курсы валют НБ РБ и Ставки сборов", buildRatesAndFeesTab());
        Tab tabUsers = new Tab("Пользователи и права доступа (RBAC)", buildUsersTab());
        Tab tabReport = new Tab("Сводный отчёт по платежам", new PaymentReportPane());
        Tab tabAudit = new Tab("Журнал истории статусов ДТ", buildAuditHistoryTab());

        TabPane tabs = new TabPane(tabRates, tabUsers, tabReport, tabAudit);
        tabs.getTabs().forEach(t -> t.setClosable(false));

        setCenter(tabs);
        reloadRatesFromSession();
        reloadUsers();
        reloadAuditHistory();
    }

    // --- Вкладка 1: Курсы валют и ставки таможенных сборов (Функция 12) ---

    private SplitPane buildRatesAndFeesTab() {
        // Левая панель: Валюты
        Label currTitle = new Label("Официальные курсы валют НБ РБ");
        currTitle.getStyleClass().add("section-header");

        TableView<Currency> currTable = new TableView<>(currencies);
        currTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(currTable, Priority.ALWAYS);

        TableColumn<Currency, String> ccCode = new TableColumn<>("Код ISO");
        ccCode.setMaxWidth(85);
        ccCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCode()));

        TableColumn<Currency, String> ccName = new TableColumn<>("Валюта");
        ccName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        TableColumn<Currency, String> ccScale = new TableColumn<>("Единиц");
        ccScale.setMaxWidth(85);
        ccScale.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getScale())));

        TableColumn<Currency, String> ccRate = new TableColumn<>("Курс к BYN");
        ccRate.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getRateToByn())));

        currTable.getColumns().addAll(ccCode, ccName, ccScale, ccRate);

        Button updateCurrBtn = new Button("Изменить курс и пересчитать черновики ДТ...");
        updateCurrBtn.getStyleClass().add("btn-primary");
        updateCurrBtn.setOnAction(e -> {
            Currency sel = currTable.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if ("BYN".equals(sel.getCode())) {
                UiAlerts.info("Базовая валюта", "Курс базовой национальной валюты BYN фиксирован (1.0000).");
                return;
            }
            TextInputDialog dlg = new TextInputDialog(String.valueOf(sel.getRateToByn()));
            dlg.setTitle("Актуализация курса валюты " + sel.getCode());
            dlg.setHeaderText("Введите новый официальный курс НБ РБ за " + sel.getScale() + " " + sel.getCode() + ":");
            dlg.setContentText("Курс в BYN:");
            dlg.showAndWait().ifPresent(val -> {
                try {
                    sel.setRateToByn(new BigDecimal(val.trim()));
                    Response r = ServerConnector.getInstance().send(CommandType.UPDATE_CURRENCY_RATE, sel);
                    if (!r.isSuccess()) UiAlerts.error("Ошибка обновления курса", r.getMessage());
                    else {
                        UiAlerts.info("Актуализация выполнена", r.getMessage());
                        reloadRatesFromSession();
                        reloadAuditHistory();
                    }
                } catch (NumberFormatException ex) {
                    UiAlerts.error("Ошибка ввода", "Укажите положительное десятичное число (например: 3.5800).");
                }
            });
        });

        VBox leftBox = new VBox(10, currTitle, new HBox(updateCurrBtn), currTable);
        leftBox.getStyleClass().add("card-pane");

        // Правая панель: Ставки таможенных сборов
        Label feeTitle = new Label("Тарифная сетка ставок таможенных сборов РБ (1010 / 1020)");
        feeTitle.getStyleClass().add("section-header");

        TableView<CustomsFeeRate> feeTable = new TableView<>(feeRates);
        feeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(feeTable, Priority.ALWAYS);

        TableColumn<CustomsFeeRate, String> cfCode = new TableColumn<>("Вид");
        cfCode.setMaxWidth(75);
        cfCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentTypeCode()));

        TableColumn<CustomsFeeRate, String> cfDesc = new TableColumn<>("Категория таможенного сбора");
        cfDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));

        TableColumn<CustomsFeeRate, String> cfRate = new TableColumn<>("Ставка, BYN");
        cfRate.setMaxWidth(120);
        cfRate.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getRateByn())));

        TableColumn<CustomsFeeRate, String> cfUnit = new TableColumn<>("Порядок взимания");
        cfUnit.setMaxWidth(160);
        cfUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnitType().getDisplayName()));

        feeTable.getColumns().addAll(cfCode, cfDesc, cfRate, cfUnit);

        Button updateFeeBtn = new Button("Актуализировать ставку сбора и пересчитать черновики...");
        updateFeeBtn.getStyleClass().add("btn-warning");
        updateFeeBtn.setOnAction(e -> {
            CustomsFeeRate sel = feeTable.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            TextInputDialog dlg = new TextInputDialog(String.valueOf(sel.getRateByn()));
            dlg.setTitle("Актуализация ставки таможенного сбора");
            dlg.setHeaderText(sel.getDescription());
            dlg.setContentText("Новая ставка в BYN:");
            dlg.showAndWait().ifPresent(val -> {
                try {
                    sel.setRateByn(new BigDecimal(val.trim()));
                    Response r = ServerConnector.getInstance().send(CommandType.UPDATE_FEE_RATE, sel);
                    if (!r.isSuccess()) UiAlerts.error("Ошибка обновления ставки", r.getMessage());
                    else {
                        UiAlerts.info("Тариф обновлён", r.getMessage());
                        reloadRatesFromSession();
                        reloadAuditHistory();
                    }
                } catch (NumberFormatException ex) {
                    UiAlerts.error("Ошибка ввода", "Укажите корректную числовую ставку в BYN.");
                }
            });
        });

        VBox rightBox = new VBox(10, feeTitle, new HBox(updateFeeBtn), feeTable);
        rightBox.getStyleClass().add("card-pane");

        SplitPane split = new SplitPane(leftBox, rightBox);
        split.setDividerPositions(0.42);
        split.setPadding(new Insets(12));
        return split;
    }

    // --- Вкладка 2: Управление учётными записями пользователей ---

    private VBox buildUsersTab() {
        TableView<User> userTable = new TableView<>(users);
        userTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(userTable, Priority.ALWAYS);

        TableColumn<User, String> uId = new TableColumn<>("ID");
        uId.setMaxWidth(60);
        uId.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getId())));

        TableColumn<User, String> uLogin = new TableColumn<>("Логин");
        uLogin.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));

        TableColumn<User, String> uName = new TableColumn<>("ФИО сотрудника");
        uName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));

        TableColumn<User, String> uRole = new TableColumn<>("Роль в системе");
        uRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole().getDisplayName()));

        TableColumn<User, String> uPos = new TableColumn<>("Должность");
        uPos.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPositionTitle()));

        TableColumn<User, String> uAct = new TableColumn<>("Статус аккаунта");
        uAct.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActive() ? "Активен" : "Заблокирован"));

        userTable.getColumns().addAll(uId, uLogin, uName, uRole, uPos, uAct);

        Button addBtn = new Button("+ Создать пользователя");
        addBtn.getStyleClass().add("btn-success");
        addBtn.setOnAction(e -> showUserEditDialog(null));

        Button editBtn = new Button("Редактировать / Сменить роль или пароль");
        editBtn.getStyleClass().add("btn-primary");
        editBtn.setOnAction(e -> {
            User sel = userTable.getSelectionModel().getSelectedItem();
            if (sel != null) showUserEditDialog(sel);
        });

        Button refreshBtn = new Button("Обновить список");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> reloadUsers());

        HBox bar = new HBox(10, addBtn, editBtn, refreshBtn);
        bar.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(12, bar, userTable);
        box.setPadding(new Insets(14));
        return box;
    }

    // --- Вкладка 4: Журнал аудита и истории смены статусов деклараций ---

    private VBox buildAuditHistoryTab() {
        TableView<DeclarationStatusHistory> histTable = new TableView<>(auditHistory);
        histTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(histTable, Priority.ALWAYS);

        TableColumn<DeclarationStatusHistory, String> hDate = new TableColumn<>("Дата и время");
        hDate.setMaxWidth(165);
        hDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getChangedAt() != null ? c.getValue().getChangedAt().format(DT_FMT) : ""));

        TableColumn<DeclarationStatusHistory, String> hReg = new TableColumn<>("Рег. номер ДТ");
        hReg.setMaxWidth(190);
        hReg.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRegistrationNumber()));

        TableColumn<DeclarationStatusHistory, String> hTrans = new TableColumn<>("Переход статуса");
        hTrans.setMaxWidth(260);
        hTrans.setCellValueFactory(c -> new SimpleStringProperty(
                (c.getValue().getOldStatus() != null ? c.getValue().getOldStatus().getDisplayName() : "Создание")
                        + " -> " + c.getValue().getNewStatus().getDisplayName()));

        TableColumn<DeclarationStatusHistory, String> hUser = new TableColumn<>("Пользователь");
        hUser.setMaxWidth(220);
        hUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangedByFullName()));

        TableColumn<DeclarationStatusHistory, String> hComm = new TableColumn<>("Комментарий / Детали операции");
        hComm.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getComment()));

        histTable.getColumns().addAll(hDate, hReg, hTrans, hUser, hComm);

        Button refreshBtn = new Button("Обновить журнал аудита");
        refreshBtn.getStyleClass().add("btn-primary");
        refreshBtn.setOnAction(e -> reloadAuditHistory());

        VBox box = new VBox(12, new HBox(refreshBtn), histTable);
        box.setPadding(new Insets(14));
        return box;
    }

    private void showUserEditDialog(User existing) {
        Dialog<UserManageRequestDto> dlg = new Dialog<>();
        dlg.setTitle(existing == null ? "Регистрация нового пользователя" : "Редактирование учётной записи");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField loginF = new TextField(existing != null ? existing.getUsername() : "");
        TextField nameF = new TextField(existing != null ? existing.getFullName() : "");
        ComboBox<Role> roleBox = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(existing != null ? existing.getRole() : Role.DECLARANT);
        TextField posF = new TextField(existing != null ? existing.getPositionTitle() : "Специалист");
        PasswordField passF = new PasswordField();
        passF.setPromptText(existing == null ? "Обязательно укажите пароль" : "Оставьте пустым, чтобы не менять");
        CheckBox activeBox = new CheckBox("Учётная запись активна (разрешён вход в систему)");
        activeBox.setSelected(existing == null || existing.isActive());

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(8); gp.setPrefWidth(470);
        gp.addRow(0, new Label("Логин:"), loginF);
        gp.addRow(1, new Label("ФИО полностью:"), nameF);
        gp.addRow(2, new Label("Роль (RBAC):"), roleBox);
        gp.addRow(3, new Label("Должность:"), posF);
        gp.addRow(4, new Label("Новый пароль:"), passF);
        gp.add(activeBox, 1, 5);
        dlg.getDialogPane().setContent(gp);

        dlg.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            User u = existing != null ? existing : new User();
            u.setUsername(loginF.getText().trim());
            u.setFullName(nameF.getText().trim());
            u.setRole(roleBox.getValue());
            u.setPositionTitle(posF.getText().trim());
            u.setActive(activeBox.isSelected());
            return new UserManageRequestDto(u, passF.getText());
        });

        dlg.showAndWait().ifPresent(dto -> {
            Response r = ServerConnector.getInstance().send(CommandType.SAVE_USER, dto);
            if (!r.isSuccess()) UiAlerts.error("Ошибка сохранения пользователя", r.getMessage());
            else reloadUsers();
        });
    }

    private void reloadRatesFromSession() {
        ClientSession.getInstance().refreshReferenceData();
        ReferenceDataBundle ref = ClientSession.getInstance().getReferenceData();
        if (ref != null) {
            currencies.setAll(ref.currencies());
            feeRates.setAll(ref.feeRates());
        }
    }

    @SuppressWarnings("unchecked")
    private void reloadUsers() {
        Response r = ServerConnector.getInstance().send(CommandType.GET_ALL_USERS, null);
        if (r.isSuccess()) {
            users.setAll((List<User>) r.getData());
        }
    }

    @SuppressWarnings("unchecked")
    private void reloadAuditHistory() {
        Response r = ServerConnector.getInstance().send(CommandType.GET_STATUS_HISTORY, null);
        if (r.isSuccess()) {
            auditHistory.setAll((List<DeclarationStatusHistory>) r.getData());
        }
    }
}
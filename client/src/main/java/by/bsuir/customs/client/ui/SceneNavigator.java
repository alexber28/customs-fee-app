package by.bsuir.customs.client.ui;

import by.bsuir.customs.client.network.ClientSession;
import by.bsuir.customs.common.model.User;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import by.bsuir.customs.client.ui.declarant.DeclarantMainView;
import by.bsuir.customs.common.enums.Role;
import by.bsuir.customs.client.ui.admin.AdminMainView;
import by.bsuir.customs.client.ui.declarant.DeclarantMainView;
import by.bsuir.customs.client.ui.inspector.InspectorMainView;

import java.io.IOException;
import java.util.Objects;

public final class SceneNavigator {
    private static Stage primaryStage;

    private SceneNavigator() {
    }

    public static void init(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void showLoginScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(SceneNavigator.class.getResource("/fxml/login.fxml"));
            Parent root = loader.load();
            applyRoot(root, "Авторизация — АИС «Таможенные сборы и декларирование»", 960, 620);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось загрузить экран login.fxml", e);
        }
    }

    public static void openRoleWorkspace(User user) {
        Parent workspaceRoot = switch (user.getRole()) {
            case DECLARANT -> new DeclarantMainView();
            case INSPECTOR -> new InspectorMainView();
            case ADMIN -> new AdminMainView();
        };
        applyRoot(workspaceRoot,
                "АИС «Таможенные сборы и ДТ» — " + user.getRole().getDisplayName() + " [" + user.getFullName() + "]",
                1280, 800);
    }

    public static HBox createTopBar(String workspaceTitle) {
        User u = ClientSession.getInstance().getCurrentUser();

        Label titleLbl = new Label(workspaceTitle);
        titleLbl.getStyleClass().add("top-bar-title");

        Label userLbl = new Label(u != null
                ? u.getFullName() + "  |  Роль: " + u.getRole().getDisplayName()
                : "");
        userLbl.getStyleClass().add("top-bar-subtitle");

        VBox leftBox = new VBox(2, titleLbl, userLbl);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshRefBtn = new Button("Обновить НСИ");
        refreshRefBtn.getStyleClass().add("btn-secondary");
        refreshRefBtn.setOnAction(e -> ClientSession.getInstance().refreshReferenceData());

        Button logoutBtn = new Button("Выйти из аккаунта");
        logoutBtn.getStyleClass().add("btn-danger");
        logoutBtn.setOnAction(e -> {
            ClientSession.getInstance().clear();
            showLoginScreen();
        });

        HBox topBar = new HBox(12, leftBox, spacer, refreshRefBtn, logoutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("top-bar");
        return topBar;
    }

    private static Parent buildTemporaryWorkspacePlaceholder(User user) {
        BorderPane pane = new BorderPane();
        pane.setTop(createTopBar("Рабочее пространство: " + user.getRole().getDisplayName()));
        Label ok = new Label("Успешный вход на сервер!\nПользователь: " + user.getFullName()
                + "\nСправочников ТН ВЭД загружено с сервера: "
                + (ClientSession.getInstance().getReferenceData() != null
                ? ClientSession.getInstance().getReferenceData().tnvedCodes().size() : 0));
        ok.setStyle("-fx-font-size: 16px; -fx-text-alignment: center;");
        pane.setCenter(ok);
        return pane;
    }

    private static void applyRoot(Parent root, String title, double width, double height) {
        Scene scene = primaryStage.getScene();
        if (scene == null) {
            scene = new Scene(root, width, height);
            String css = Objects.requireNonNull(
                    SceneNavigator.class.getResource("/css/styles.css")).toExternalForm();
            scene.getStylesheets().add(css);
            primaryStage.setScene(scene);
        } else {
            scene.setRoot(root);
            primaryStage.setWidth(width);
            primaryStage.setHeight(height);
            primaryStage.centerOnScreen();
        }
        primaryStage.setTitle(title);
        primaryStage.show();
    }
}
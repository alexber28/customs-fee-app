package by.bsuir.customs.client.ui;

import by.bsuir.customs.client.network.ClientSession;
import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.common.dto.LoginRequestDto;
import by.bsuir.customs.common.dto.LoginResponseDto;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private Label statusLabel;
    @FXML private Button loginButton;

    @FXML
    public void initialize() {
        ServerConnector connector = ServerConnector.getInstance();
        hostField.setText(connector.getHost());
        portField.setText(String.valueOf(connector.getPort()));
        statusLabel.setText("");
    }

    @FXML
    private void onLoginClick() {
        statusLabel.setText("");
        String username = usernameField.getText() != null ? usernameField.getText().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText() : "";

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Пожалуйста, укажите логин и пароль.");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            statusLabel.setText("Некорректный номер TCP-порта.");
            return;
        }

        try {
            ServerConnector.getInstance().connect(hostField.getText().trim(), port);
        } catch (IOException e) {
            statusLabel.setText("Сервер недоступен (" + hostField.getText().trim() + ":" + port + "). Запустите ServerMain.");
            return;
        }

        Response response = ServerConnector.getInstance().send(
                CommandType.LOGIN, new LoginRequestDto(username, password));

        if (!response.isSuccess()) {
            statusLabel.setText(response.getMessage());
            return;
        }

        LoginResponseDto loginData = response.getDataAs(LoginResponseDto.class);
        ClientSession.getInstance().startSession(loginData.sessionToken(), loginData.user());
        SceneNavigator.openRoleWorkspace(loginData.user());
    }

    @FXML
    private void fillDeclarant() {
        usernameField.setText("declarant");
        passwordField.setText("decl123");
    }

    @FXML
    private void fillInspector() {
        usernameField.setText("inspector");
        passwordField.setText("insp123");
    }

    @FXML
    private void fillAdmin() {
        usernameField.setText("admin");
        passwordField.setText("admin123");
    }
}
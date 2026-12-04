package by.bsuir.customs.client;

import by.bsuir.customs.client.network.ClientSession;
import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.ui.SceneNavigator;
import javafx.application.Application;
import javafx.stage.Stage;

public class ClientMain extends Application {

    @Override
    public void start(Stage primaryStage) {
        SceneNavigator.init(primaryStage);
        SceneNavigator.showLoginScreen();
    }

    @Override
    public void stop() {
        ClientSession.getInstance().clear();
        ServerConnector.getInstance().disconnect();
    }
}
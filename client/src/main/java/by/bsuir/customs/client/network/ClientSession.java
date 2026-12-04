package by.bsuir.customs.client.network;

import by.bsuir.customs.common.dto.ReferenceDataBundle;
import by.bsuir.customs.common.model.User;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;

public final class ClientSession {
    private static final ClientSession INSTANCE = new ClientSession();

    private User currentUser;
    private ReferenceDataBundle referenceData;

    private ClientSession() {
    }

    public static ClientSession getInstance() {
        return INSTANCE;
    }

    public void startSession(String token, User user) {
        ServerConnector.getInstance().setSessionToken(token);
        this.currentUser = user;
        refreshReferenceData();
    }

    public void refreshReferenceData() {
        Response resp = ServerConnector.getInstance().send(CommandType.GET_REFERENCE_DATA, null);
        if (resp.isSuccess() && resp.getData() instanceof ReferenceDataBundle bundle) {
            this.referenceData = bundle;
        }
    }

    public void clear() {
        if (ServerConnector.getInstance().getSessionToken() != null) {
            ServerConnector.getInstance().send(CommandType.LOGOUT, null);
        }
        ServerConnector.getInstance().setSessionToken(null);
        this.currentUser = null;
        this.referenceData = null;
    }

    public User getCurrentUser() { return currentUser; }
    public ReferenceDataBundle getReferenceData() { return referenceData; }
}
package by.bsuir.customs.server.network;

import by.bsuir.customs.common.enums.Role;
import by.bsuir.customs.common.exception.AuthException;
import by.bsuir.customs.common.model.User;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Потокобезопасный менеджер пользовательских сессий и контроля доступа по ролям (RBAC).
 */
public final class SessionManager {
    private static final SessionManager INSTANCE = new SessionManager();
    private final Map<String, User> activeSessions = new ConcurrentHashMap<>();

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public String createSession(User user) {
        String token = UUID.randomUUID().toString();
        User safeCopy = new User(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getPositionTitle(),
                user.isActive()
        );
        activeSessions.put(token, safeCopy);
        return token;
    }

    public void invalidateSession(String token) {
        if (token != null) {
            activeSessions.remove(token);
        }
    }

    public User requireAuthenticated(String token) throws AuthException {
        if (token == null || token.isBlank()) {
            throw new AuthException("Сессия не авторизована: отсутствует токен доступа.");
        }
        User user = activeSessions.get(token);
        if (user == null) {
            throw new AuthException("Сессия истекла или недействительна. Выполните вход повторно.");
        }
        if (!user.isActive()) {
            activeSessions.remove(token);
            throw new AuthException("Учётная запись пользователя заблокирована администратором.");
        }
        return user;
    }

    public User requireRole(String token, Role... allowedRoles) throws AuthException {
        User user = requireAuthenticated(token);
        for (Role role : allowedRoles) {
            if (user.getRole() == role) {
                return user;
            }
        }
        throw new AuthException("Недостаточно прав доступа. Требуется роль: " + Arrays.toString(allowedRoles));
    }
}
package by.bsuir.customs.server.network;

import by.bsuir.customs.common.dto.*;
import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.Role;
import by.bsuir.customs.common.exception.AuthException;
import by.bsuir.customs.common.exception.CustomsSystemException;
import by.bsuir.customs.common.exception.ValidationException;
import by.bsuir.customs.common.model.*;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Request;
import by.bsuir.customs.common.protocol.Response;
import by.bsuir.customs.server.dao.*;
import by.bsuir.customs.server.service.CalculationService;
import by.bsuir.customs.server.service.ExportService;
import by.bsuir.customs.server.service.ValidationService;
import by.bsuir.customs.server.util.PasswordHasher;

import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Центральный маршрутизатор сетевых команд сервера (паттерн Command).
 */
public class CommandDispatcher {

    @FunctionalInterface
    public interface CommandHandler {
        Response handle(Request request) throws Exception;
    }

    private final Map<CommandType, CommandHandler> handlers = new EnumMap<>(CommandType.class);
    private final SessionManager sessionManager = SessionManager.getInstance();

    private final UserDao userDao = new UserDao();
    private final CurrencyDao currencyDao = new CurrencyDao();
    private final CustomsFeeRateDao feeRateDao = new CustomsFeeRateDao();
    private final TnvedCodeDao tnvedCodeDao = new TnvedCodeDao();
    private final CounterpartyDao counterpartyDao = new CounterpartyDao();
    private final OrganizationProductDao productDao = new OrganizationProductDao();
    private final DeclarationDao declarationDao = new DeclarationDao();

    private final CalculationService calculationService = new CalculationService(currencyDao, feeRateDao, tnvedCodeDao);
    private final ValidationService validationService = new ValidationService();
    private final ExportService exportService = new ExportService();

    public CommandDispatcher() {
        registerHandlers();
    }

    private void registerHandlers() {
        handlers.put(CommandType.PING, req -> Response.ok("PONG", "Сервер таможенного декларирования активен"));
        handlers.put(CommandType.LOGIN, this::handleLogin);
        handlers.put(CommandType.LOGOUT, this::handleLogout);

        handlers.put(CommandType.GET_REFERENCE_DATA, this::handleGetReferenceData);
        handlers.put(CommandType.SAVE_COUNTERPARTY, this::handleSaveCounterparty);
        handlers.put(CommandType.DELETE_COUNTERPARTY, this::handleDeleteCounterparty);
        handlers.put(CommandType.SAVE_PRODUCT, this::handleSaveProduct);
        handlers.put(CommandType.DELETE_PRODUCT, this::handleDeleteProduct);

        handlers.put(CommandType.SEARCH_DECLARATIONS, this::handleSearchDeclarations);
        handlers.put(CommandType.GET_DECLARATION_DETAILS, this::handleGetDeclarationDetails);
        handlers.put(CommandType.CALCULATE_PREVIEW, this::handleCalculatePreview);
        handlers.put(CommandType.SAVE_DECLARATION_DRAFT, this::handleSaveDeclarationDraft);
        handlers.put(CommandType.VALIDATE_DECLARATION, this::handleValidateDeclaration);
        handlers.put(CommandType.SUBMIT_DECLARATION, this::handleSubmitDeclaration);
        handlers.put(CommandType.DELETE_DRAFT_DECLARATION, this::handleDeleteDraft);
        handlers.put(CommandType.EXPORT_DECLARATION, this::handleExportDeclaration);

        handlers.put(CommandType.APPLY_KTS_ADJUSTMENT, this::handleApplyKtsAdjustment);
        handlers.put(CommandType.MAKE_INSPECTOR_DECISION, this::handleMakeInspectorDecision);

        handlers.put(CommandType.GET_ALL_USERS, this::handleGetAllUsers);
        handlers.put(CommandType.SAVE_USER, this::handleSaveUser);
        handlers.put(CommandType.UPDATE_CURRENCY_RATE, this::handleUpdateCurrencyRate);
        handlers.put(CommandType.UPDATE_FEE_RATE, this::handleUpdateFeeRate);
        handlers.put(CommandType.GENERATE_PAYMENT_REPORT, this::handleGeneratePaymentReport);
        handlers.put(CommandType.GET_STATUS_HISTORY, this::handleGetStatusHistory);
    }

    public Response dispatch(Request request) {
        if (request == null || request.getCommandType() == null) {
            return Response.error("Некорректный сетевой запрос: не указан тип команды.");
        }
        CommandHandler handler = handlers.get(request.getCommandType());
        if (handler == null) {
            return Response.error("Команда не поддерживается сервером: " + request.getCommandType());
        }
        try {
            return handler.handle(request);
        } catch (ValidationException ve) {
            return Response.error(ve.getMessage(), new ArrayList<>(ve.getViolations()));
        } catch (CustomsSystemException cse) {
            return Response.error(cse.getMessage());
        } catch (SQLException sqle) {
            System.err.println("[SQL ERROR] " + sqle.getMessage());
            return Response.error("Ошибка базы данных: " + sqle.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Response.error("Внутренняя ошибка сервера: " + e.getMessage());
        }
    }

    // --- 1. Аутентификация и сессии (Функция 1) ---

    private Response handleLogin(Request req) throws Exception {
        LoginRequestDto dto = req.getPayloadAs(LoginRequestDto.class);
        if (dto == null || dto.username() == null || dto.password() == null) {
            throw new AuthException("Введите логин и пароль.");
        }
        User user = userDao.findByUsername(dto.username().trim())
                .orElseThrow(() -> new AuthException("Неверный логин или пароль."));
        if (!user.isActive()) {
            throw new AuthException("Ваша учётная запись деактивирована администратором.");
        }
        if (!PasswordHasher.matches(dto.password(), user.getPasswordHash())) {
            throw new AuthException("Неверный логин или пароль.");
        }
        String token = sessionManager.createSession(user);
        user.setPasswordHash(null);
        return Response.ok("Вход выполнен успешно", new LoginResponseDto(token, user));
    }

    private Response handleLogout(Request req) {
        sessionManager.invalidateSession(req.getSessionToken());
        return Response.ok("Сессия завершена", null);
    }

    // --- 2. Справочники НСИ и каталоги организации (Функция 3) ---

    private Response handleGetReferenceData(Request req) throws Exception {
        sessionManager.requireAuthenticated(req.getSessionToken());
        ReferenceDataBundle bundle = new ReferenceDataBundle(
                currencyDao.findAll(),
                feeRateDao.findAll(),
                tnvedCodeDao.findAll(),
                counterpartyDao.findAll(),
                productDao.findAll()
        );
        return Response.ok(bundle);
    }

    private Response handleSaveCounterparty(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT, Role.ADMIN);
        Counterparty cp = req.getPayloadAs(Counterparty.class);
        Counterparty saved = counterpartyDao.save(cp);
        return Response.ok("Контрагент сохранён", saved);
    }

    private Response handleDeleteCounterparty(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT, Role.ADMIN);
        Integer id = req.getPayloadAs(Integer.class);
        counterpartyDao.deleteById(id);
        return Response.ok("Контрагент удалён", null);
    }

    private Response handleSaveProduct(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT, Role.ADMIN);
        OrganizationProduct prod = req.getPayloadAs(OrganizationProduct.class);
        OrganizationProduct saved = productDao.save(prod);
        return Response.ok("Товар сохранён в справочнике организации", saved);
    }

    private Response handleDeleteProduct(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT, Role.ADMIN);
        Integer id = req.getPayloadAs(Integer.class);
        productDao.deleteById(id);
        return Response.ok("Товар удалён из справочника", null);
    }

    // --- 3. Поиск, расчёты, сохранение, ФЛК, подача и экспорт (Функции 2–9) ---

    private Response handleSearchDeclarations(Request req) throws Exception {
        User currentUser = sessionManager.requireAuthenticated(req.getSessionToken());
        DeclarationSearchFilter filter = req.getPayloadAs(DeclarationSearchFilter.class);
        Integer restrictDeclarantId = (currentUser.getRole() == Role.DECLARANT) ? currentUser.getId() : null;
        List<CustomsDeclaration> list = declarationDao.search(filter, restrictDeclarantId);
        return Response.ok((Serializable) new ArrayList<>(list));
    }

    private Response handleGetDeclarationDetails(Request req) throws Exception {
        sessionManager.requireAuthenticated(req.getSessionToken());
        Integer id = req.getPayloadAs(Integer.class);
        CustomsDeclaration decl = declarationDao.findFullById(id)
                .orElseThrow(() -> new CustomsSystemException("Декларация с ID=" + id + " не найдена."));
        return Response.ok(decl);
    }

    private Response handleCalculatePreview(Request req) throws Exception {
        sessionManager.requireAuthenticated(req.getSessionToken());
        CustomsDeclaration decl = req.getPayloadAs(CustomsDeclaration.class);
        CustomsDeclaration calculated = calculationService.recalculateDeclaration(decl);
        return Response.ok("Расчёт таможенных сборов и платежей выполнен", calculated);
    }

    private Response handleSaveDeclarationDraft(Request req) throws Exception {
        User declarant = sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT);
        CustomsDeclaration incoming = req.getPayloadAs(CustomsDeclaration.class);

        DeclarationStatus oldStatus = null;
        if (incoming.getId() != null) {
            CustomsDeclaration existing = declarationDao.findFullById(incoming.getId())
                    .orElseThrow(() -> new CustomsSystemException("Редактируемая декларация не найдена."));
            if (!existing.getStatus().isEditableByDeclarant()) {
                throw new CustomsSystemException("Редактирование запрещено в текущем статусе: " + existing.getStatus().getDisplayName());
            }
            oldStatus = existing.getStatus();
            incoming.setStatus(existing.getStatus());
            incoming.setRegistrationNumber(existing.getRegistrationNumber());
        } else {
            incoming.setStatus(DeclarationStatus.DRAFT);
        }

        incoming.setDeclarantId(declarant.getId());
        calculationService.recalculateDeclaration(incoming);

        String comment = (oldStatus == null) ? "Создан черновик декларации и рассчитаны платежи" : null;
        CustomsDeclaration saved = declarationDao.saveFullTransactional(incoming, declarant.getId(), oldStatus, comment);
        return Response.ok("Декларация сохранена и пересчитана", saved);
    }

    private Response handleValidateDeclaration(Request req) throws Exception {
        sessionManager.requireAuthenticated(req.getSessionToken());
        CustomsDeclaration decl = req.getPayloadAs(CustomsDeclaration.class);
        calculationService.recalculateDeclaration(decl);
        ValidationResultDto result = validationService.validate(decl);
        String msg = result.valid()
                ? "Форматно-логический контроль успешно пройден (ошибок не обнаружено)"
                : "Обнаружены ошибки ФЛК: " + result.errors().size() + " шт.";
        return Response.ok(msg, result);
    }

    private Response handleSubmitDeclaration(Request req) throws Exception {
        User declarant = sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT);
        CustomsDeclaration incoming = req.getPayloadAs(CustomsDeclaration.class);

        DeclarationStatus oldStatus = DeclarationStatus.DRAFT;
        if (incoming.getId() != null) {
            CustomsDeclaration existing = declarationDao.findFullById(incoming.getId())
                    .orElseThrow(() -> new CustomsSystemException("Декларация не найдена."));
            if (!existing.getStatus().isEditableByDeclarant()) {
                throw new CustomsSystemException("Подача невозможна из статуса: " + existing.getStatus().getDisplayName());
            }
            oldStatus = existing.getStatus();
            incoming.setRegistrationNumber(existing.getRegistrationNumber());
        }

        incoming.setDeclarantId(declarant.getId());
        calculationService.recalculateDeclaration(incoming);

        ValidationResultDto flk = validationService.validate(incoming);
        if (!flk.valid()) {
            throw new ValidationException(flk.errors());
        }

        incoming.setStatus(DeclarationStatus.SUBMITTED);
        incoming.setSubmittedAt(LocalDateTime.now());

        String historyComment = (oldStatus == DeclarationStatus.RETURNED)
                ? "Повторная подача декларации после устранения замечаний инспектора"
                : "Декларация прошла ФЛК и подана на таможенный контроль";

        CustomsDeclaration saved = declarationDao.saveFullTransactional(incoming, declarant.getId(), oldStatus, historyComment);
        return Response.ok("Декларация успешно подана на таможенный контроль", saved);
    }

    private Response handleDeleteDraft(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.DECLARANT);
        Integer id = req.getPayloadAs(Integer.class);
        declarationDao.deleteDraftById(id);
        return Response.ok("Черновик декларации удалён", null);
    }

    private Response handleExportDeclaration(Request req) throws Exception {
        sessionManager.requireAuthenticated(req.getSessionToken());
        Integer id = req.getPayloadAs(Integer.class);
        CustomsDeclaration decl = declarationDao.findFullById(id)
                .orElseThrow(() -> new CustomsSystemException("Декларация не найдена."));
        ExportDocumentDto exported = exportService.exportDeclaration(decl);
        return Response.ok("Сформированы файлы XML и печатного бланка HTML", exported);
    }

    // --- 4. Таможенный контроль и КТС инспектора (Функции 10, 11) ---

    private Response handleApplyKtsAdjustment(Request req) throws Exception {
        User inspector = sessionManager.requireRole(req.getSessionToken(), Role.INSPECTOR);
        KtsAdjustmentDto dto = req.getPayloadAs(KtsAdjustmentDto.class);

        CustomsDeclaration decl = declarationDao.findFullById(dto.declarationId())
                .orElseThrow(() -> new CustomsSystemException("Декларация не найдена."));

        if (decl.getStatus() != DeclarationStatus.SUBMITTED && decl.getStatus() != DeclarationStatus.KT_ADJUSTED) {
            throw new CustomsSystemException("Проведение КТС доступно только для поданных на контроль деклараций.");
        }

        BigDecimal oldTotalPayments = decl.getTotalPaymentsByn();
        DeclarationStatus oldStatus = decl.getStatus();

        if (dto.itemAdjustmentsByn() != null) {
            for (DeclarationItem item : decl.getItems()) {
                BigDecimal adj = dto.itemAdjustmentsByn().get(item.getItemNumber());
                if (adj != null) {
                    item.setKtsAdjustmentByn(adj);
                }
            }
        }

        calculationService.recalculateDeclaration(decl);
        BigDecimal deltaPayable = decl.getTotalPaymentsByn().subtract(oldTotalPayments);

        decl.setStatus(DeclarationStatus.KT_ADJUSTED);
        decl.setInspectorId(inspector.getId());
        String ktsNote = (dto.comment() != null && !dto.comment().isBlank() ? dto.comment().trim() : "Проведена КТС")
                + " (Изменение суммы платежей: " + (deltaPayable.signum() >= 0 ? "+" : "") + deltaPayable + " BYN)";
        decl.setInspectorComment(ktsNote);

        CustomsDeclaration saved = declarationDao.saveFullTransactional(decl, inspector.getId(), oldStatus, ktsNote);
        return Response.ok("КТС проведена, таможенные сборы и пошлины пересчитаны", saved);
    }

    private Response handleMakeInspectorDecision(Request req) throws Exception {
        User inspector = sessionManager.requireRole(req.getSessionToken(), Role.INSPECTOR);
        InspectorDecisionDto dto = req.getPayloadAs(InspectorDecisionDto.class);

        if (dto.comment() == null || dto.comment().isBlank()) {
            throw new CustomsSystemException("При вынесении решения комментарий инспектора обязателен.");
        }
        if (dto.targetStatus() != DeclarationStatus.RELEASED
                && dto.targetStatus() != DeclarationStatus.RETURNED
                && dto.targetStatus() != DeclarationStatus.REJECTED) {
            throw new CustomsSystemException("Недопустимый целевой статус решения: " + dto.targetStatus());
        }

        CustomsDeclaration decl = declarationDao.findFullById(dto.declarationId())
                .orElseThrow(() -> new CustomsSystemException("Декларация не найдена."));

        DeclarationStatus oldStatus = decl.getStatus();
        decl.setStatus(dto.targetStatus());
        decl.setInspectorId(inspector.getId());
        decl.setInspectorComment(dto.comment().trim());
        decl.setDecidedAt(LocalDateTime.now());

        CustomsDeclaration saved = declarationDao.saveFullTransactional(
                decl, inspector.getId(), oldStatus,
                "Решение инспектора [" + dto.targetStatus().getDisplayName() + "]: " + dto.comment().trim()
        );
        return Response.ok("Решение по декларации зафиксировано: " + dto.targetStatus().getDisplayName(), saved);
    }

    // --- 5. Администрирование, актуализация ставок и отчётность (Функции 12, 13) ---

    private Response handleGetAllUsers(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.ADMIN);
        return Response.ok((Serializable) new ArrayList<>(userDao.findAll()));
    }

    private Response handleSaveUser(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.ADMIN);
        UserManageRequestDto dto = req.getPayloadAs(UserManageRequestDto.class);
        if (dto.user().getId() == null && (dto.rawPassword() == null || dto.rawPassword().isBlank())) {
            throw new CustomsSystemException("Для нового пользователя необходимо задать пароль.");
        }
        String hash = (dto.rawPassword() != null && !dto.rawPassword().isBlank())
                ? PasswordHasher.sha256(dto.rawPassword())
                : null;
        User saved = userDao.save(dto.user(), hash);
        return Response.ok("Учётная запись пользователя сохранена", saved);
    }

    private Response handleUpdateCurrencyRate(Request req) throws Exception {
        User admin = sessionManager.requireRole(req.getSessionToken(), Role.ADMIN);
        Currency updated = req.getPayloadAs(Currency.class);
        if (updated.getRateToByn() == null || updated.getRateToByn().compareTo(BigDecimal.ZERO) <= 0) {
            throw new CustomsSystemException("Курс валюты должен быть строго положительным.");
        }
        currencyDao.updateRate(updated.getCode(), updated.getRateToByn());
        int recalculatedCount = recalculateAllDrafts(admin.getId(),
                "Автопересчёт черновика после обновления курса валюты " + updated.getCode());
        return Response.ok("Курс " + updated.getCode() + " обновлён. Пересчитано черновиков: " + recalculatedCount,
                recalculatedCount);
    }

    private Response handleUpdateFeeRate(Request req) throws Exception {
        User admin = sessionManager.requireRole(req.getSessionToken(), Role.ADMIN);
        CustomsFeeRate rate = req.getPayloadAs(CustomsFeeRate.class);
        if (rate.getRateByn() == null || rate.getRateByn().compareTo(BigDecimal.ZERO) < 0) {
            throw new CustomsSystemException("Ставка сбора не может быть отрицательной.");
        }
        feeRateDao.updateRateByn(rate.getId(), rate.getRateByn());
        int recalculatedCount = recalculateAllDrafts(admin.getId(),
                "Автопересчёт черновика после актуализации ставки таможенного сбора (" + rate.getFeeCode() + ")");
        return Response.ok("Ставка сбора обновлена. Пересчитано черновиков: " + recalculatedCount,
                recalculatedCount);
    }

    private int recalculateAllDrafts(int actorUserId, String auditNote) throws Exception {
        List<CustomsDeclaration> drafts = declarationDao.findAllByStatusFull(DeclarationStatus.DRAFT);
        for (CustomsDeclaration draft : drafts) {
            calculationService.recalculateDeclaration(draft);
            declarationDao.saveFullTransactional(draft, actorUserId, DeclarationStatus.DRAFT, auditNote);
        }
        return drafts.size();
    }

    private Response handleGeneratePaymentReport(Request req) throws Exception {
        sessionManager.requireRole(req.getSessionToken(), Role.ADMIN, Role.INSPECTOR);
        PaymentReportSummaryDto.ReportRequest rr = req.getPayloadAs(PaymentReportSummaryDto.ReportRequest.class);
        PaymentReportSummaryDto report = declarationDao.buildPaymentReport(
                rr != null ? rr.dateFrom() : null,
                rr != null ? rr.dateTo() : null
        );
        return Response.ok("Сводный отчёт сформирован", report);
    }

    private Response handleGetStatusHistory(Request req) throws Exception {
        sessionManager.requireAuthenticated(req.getSessionToken());
        Integer declarationIdOrNull = req.getPayloadAs(Integer.class);
        List<DeclarationStatusHistory> history = declarationDao.findStatusHistory(declarationIdOrNull);
        return Response.ok((Serializable) new ArrayList<>(history));
    }
}
package by.bsuir.customs.common.protocol;

/**
 * Команды прикладного сетевого протокола поверх TCP Sockets (паттерн Command на сервере).
 */
public enum CommandType {
    // Сессия и авторизация (Функция 1)
    LOGIN,
    LOGOUT,
    PING,

    // Справочники НСИ и организации (Функции 3, 12)
    GET_REFERENCE_DATA,       // Загрузить одним пакетом валюты, ставки сборов, ТН ВЭД, контрагентов и товары
    SAVE_COUNTERPARTY,
    DELETE_COUNTERPARTY,
    SAVE_PRODUCT,
    DELETE_PRODUCT,

    // Работа с декларациями, расчётами и ФЛК
    SEARCH_DECLARATIONS,
    GET_DECLARATION_DETAILS,
    SAVE_DECLARATION_DRAFT,   // Сохранение + авторасчёт ТС, сборов, пошлин и НДС на сервере
    CALCULATE_PREVIEW,        // Предварительный расчёт без сохранения в БД
    VALIDATE_DECLARATION,     // Форматно-логический контроль (ФЛК)
    SUBMIT_DECLARATION,       // Подача декларации на таможенный контроль
    DELETE_DRAFT_DECLARATION,
    EXPORT_DECLARATION,       // Генерация XML и печатного HTML-бланка

    // Таможенный контроль инспектора
    APPLY_KTS_ADJUSTMENT,     // КТС с автоматическим пересчётом сборов и платежей
    MAKE_INSPECTOR_DECISION,  // Выпуск / Возврат на доработку / Отказ

    // Администрирование и отчётность
    GET_ALL_USERS,
    SAVE_USER,
    UPDATE_CURRENCY_RATE,     // Обновление курса + пересчёт всех черновиков
    UPDATE_FEE_RATE,          // Обновление ставки сбора + пересчёт всех черновиков
    GENERATE_PAYMENT_REPORT,
    GET_STATUS_HISTORY
}
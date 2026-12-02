package by.bsuir.customs.server.service.strategy;

import by.bsuir.customs.common.enums.ProcedureType;

/**
 * Фабрика стратегий расчёта таможенных сборов и платежей по типу процедуры (Factory Method).
 */
public final class PaymentStrategyFactory {
    private PaymentStrategyFactory() {
    }

    public static ProcedurePaymentStrategy getStrategy(ProcedureType procedureType) {
        if (procedureType == null) {
            return new ImportPaymentStrategy();
        }
        return switch (procedureType) {
            case IM40 -> new ImportPaymentStrategy();
            case EK10 -> new ExportPaymentStrategy();
            case TR80 -> new TransitPaymentStrategy();
        };
    }
}
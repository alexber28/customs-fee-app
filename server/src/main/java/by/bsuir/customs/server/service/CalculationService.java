package by.bsuir.customs.server.service;

import by.bsuir.customs.common.exception.CustomsCalculationException;
import by.bsuir.customs.common.model.*;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import by.bsuir.customs.server.dao.CurrencyDao;
import by.bsuir.customs.server.dao.CustomsFeeRateDao;
import by.bsuir.customs.server.dao.TnvedCodeDao;
import by.bsuir.customs.server.service.strategy.PaymentStrategyFactory;
import by.bsuir.customs.server.service.strategy.ProcedurePaymentStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Центральный серверный сервис расчёта таможенной стоимости, сборов и платежей (Функции 4, 5, 6, 11, 12).
 */
public class CalculationService {

    private final CurrencyDao currencyDao;
    private final CustomsFeeRateDao feeRateDao;
    private final TnvedCodeDao tnvedCodeDao;

    public CalculationService() {
        this(new CurrencyDao(), new CustomsFeeRateDao(), new TnvedCodeDao());
    }

    public CalculationService(CurrencyDao currencyDao, CustomsFeeRateDao feeRateDao, TnvedCodeDao tnvedCodeDao) {
        this.currencyDao = currencyDao;
        this.feeRateDao = feeRateDao;
        this.tnvedCodeDao = tnvedCodeDao;
    }

    /**
     * Полный пересчёт декларации на основе актуальных справочников БД.
     */
    public CustomsDeclaration recalculateDeclaration(CustomsDeclaration declaration) throws CustomsCalculationException {
        try {
            Currency contractCurrency = currencyDao.findByCode(declaration.getContractCurrencyCode())
                    .orElseThrow(() -> new CustomsCalculationException(
                            "Валюта контракта не найдена: " + declaration.getContractCurrencyCode()));

            BigDecimal eurUnitRate = currencyDao.findByCode("EUR")
                    .map(Currency::getUnitRateToByn)
                    .orElse(BigDecimal.valueOf(3.54));

            Map<String, TnvedCode> tnvedMap = new HashMap<>();
            for (TnvedCode code : tnvedCodeDao.findAll()) {
                tnvedMap.put(code.getCode(), code);
            }

            Map<Integer, CustomsFeeRate> feeRateMap = new HashMap<>();
            for (CustomsFeeRate rate : feeRateDao.findAll()) {
                feeRateMap.put(rate.getId(), rate);
            }

            return performCalculation(declaration, contractCurrency, eurUnitRate, tnvedMap, feeRateMap);
        } catch (SQLException e) {
            throw new CustomsCalculationException("Ошибка чтения тарифных справочников из БД", e);
        }
    }

    /**
     * Чистый детерминированный метод расчёта (удобен в том числе для модульного тестирования JUnit 5).
     */
    public CustomsDeclaration performCalculation(
            CustomsDeclaration declaration,
            Currency contractCurrency,
            BigDecimal eurUnitRateByn,
            Map<String, TnvedCode> tnvedMap,
            Map<Integer, CustomsFeeRate> feeRateMap) throws CustomsCalculationException {

        BigDecimal unitExchangeRate = contractCurrency.getUnitRateToByn();
        declaration.setAppliedExchangeRate(contractCurrency.getRateToByn());

        List<DeclarationItem> items = declaration.getItems();
        BigDecimal totalGrossWeight = BigDecimal.ZERO;
        BigDecimal totalInvoiceCurrency = BigDecimal.ZERO;

        int idx = 1;
        for (DeclarationItem item : items) {
            if (item.getItemNumber() <= 0) {
                item.setItemNumber(idx);
            }
            idx++;
            if (item.getGrossWeightKg() != null) {
                totalGrossWeight = totalGrossWeight.add(item.getGrossWeightKg());
            }
            if (item.getInvoiceValueCurrency() != null) {
                totalInvoiceCurrency = totalInvoiceCurrency.add(item.getInvoiceValueCurrency());
            }
        }

        BigDecimal transportCostsCurrency = declaration.getTransportCostsCurrency() != null
                ? declaration.getTransportCostsCurrency()
                : BigDecimal.ZERO;
        BigDecimal totalTransportByn = AbstractCustomsPayment.roundByn(
                transportCostsCurrency.multiply(unitExchangeRate));

        BigDecimal totalCustomsValueByn = BigDecimal.ZERO;
        BigDecimal allocatedTransportSum = BigDecimal.ZERO;

        for (int i = 0; i < items.size(); i++) {
            DeclarationItem item = items.get(i);
            BigDecimal invoiceByn = AbstractCustomsPayment.roundByn(
                    item.getInvoiceValueCurrency().multiply(unitExchangeRate));

            BigDecimal itemTransportByn = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            if (totalTransportByn.compareTo(BigDecimal.ZERO) > 0 && totalGrossWeight.compareTo(BigDecimal.ZERO) > 0) {
                if (i == items.size() - 1) {
                    // На последнюю позицию относим остаток копеек, чтобы сумма распределения сошлась идеально
                    itemTransportByn = totalTransportByn.subtract(allocatedTransportSum);
                } else {
                    itemTransportByn = totalTransportByn
                            .multiply(item.getGrossWeightKg())
                            .divide(totalGrossWeight, 2, RoundingMode.HALF_UP);
                    allocatedTransportSum = allocatedTransportSum.add(itemTransportByn);
                }
            }
            item.setAllocatedTransportByn(itemTransportByn);

            BigDecimal ktsAdj = item.getKtsAdjustmentByn() != null
                    ? AbstractCustomsPayment.roundByn(item.getKtsAdjustmentByn())
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            item.setKtsAdjustmentByn(ktsAdj);

            BigDecimal itemCustomsValue = AbstractCustomsPayment.roundByn(
                    invoiceByn.add(itemTransportByn).add(ktsAdj));
            if (itemCustomsValue.compareTo(BigDecimal.ZERO) < 0) {
                throw new CustomsCalculationException(
                        "Таможенная стоимость позиции №" + item.getItemNumber() + " не может быть отрицательной");
            }
            item.setCustomsValueByn(itemCustomsValue);
            totalCustomsValueByn = totalCustomsValueByn.add(itemCustomsValue);
        }

        declaration.setTotalInvoiceAmount(AbstractCustomsPayment.roundByn(totalInvoiceCurrency));
        declaration.setTotalCustomsValueByn(AbstractCustomsPayment.roundByn(totalCustomsValueByn));

        ProcedurePaymentStrategy strategy = PaymentStrategyFactory.getStrategy(declaration.getProcedureType());
        List<AbstractCustomsPayment> payments = strategy.calculatePayments(
                declaration, tnvedMap, feeRateMap, eurUnitRateByn);
        declaration.setPayments(payments);

        BigDecimal totalFeeByn = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalPaymentsByn = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (AbstractCustomsPayment p : payments) {
            if ("1010".equals(p.getPaymentTypeCode()) || "1020".equals(p.getPaymentTypeCode())) {
                totalFeeByn = totalFeeByn.add(p.getAmountByn());
            }
            totalPaymentsByn = totalPaymentsByn.add(p.getAmountByn());
        }

        declaration.setTotalFeeByn(AbstractCustomsPayment.roundByn(totalFeeByn));
        declaration.setTotalPaymentsByn(AbstractCustomsPayment.roundByn(totalPaymentsByn));
        return declaration;
    }
}
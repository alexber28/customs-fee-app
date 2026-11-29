package by.bsuir.customs.common.dto;

import by.bsuir.customs.common.model.*;

import java.io.Serializable;
import java.util.List;

public record ReferenceDataBundle(
        List<Currency> currencies,
        List<CustomsFeeRate> feeRates,
        List<TnvedCode> tnvedCodes,
        List<Counterparty> counterparties,
        List<OrganizationProduct> products
) implements Serializable {
}
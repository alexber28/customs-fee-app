package by.bsuir.customs.common.dto;

import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.ProcedureType;

import java.io.Serializable;
import java.time.LocalDate;

public record DeclarationSearchFilter(
        String registrationNumberQuery,
        String counterpartyQuery,
        ProcedureType procedureType,
        DeclarationStatus status,
        LocalDate dateFrom,
        LocalDate dateTo
) implements Serializable {
}
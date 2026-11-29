package by.bsuir.customs.common.dto;

import by.bsuir.customs.common.enums.DeclarationStatus;

import java.io.Serializable;

public record InspectorDecisionDto(
        int declarationId,
        DeclarationStatus targetStatus,
        String comment
) implements Serializable {
}
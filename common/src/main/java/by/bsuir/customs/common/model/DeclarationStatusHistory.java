package by.bsuir.customs.common.model;

import by.bsuir.customs.common.enums.DeclarationStatus;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

public class DeclarationStatusHistory implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer id;
    private Integer declarationId;
    private String registrationNumber;
    private Integer changedByUserId;
    private String changedByFullName;
    private DeclarationStatus oldStatus;
    private DeclarationStatus newStatus;
    private String comment;
    private LocalDateTime changedAt;

    public DeclarationStatusHistory() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getDeclarationId() { return declarationId; }
    public void setDeclarationId(Integer declarationId) { this.declarationId = declarationId; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public Integer getChangedByUserId() { return changedByUserId; }
    public void setChangedByUserId(Integer changedByUserId) { this.changedByUserId = changedByUserId; }

    public String getChangedByFullName() { return changedByFullName; }
    public void setChangedByFullName(String changedByFullName) { this.changedByFullName = changedByFullName; }

    public DeclarationStatus getOldStatus() { return oldStatus; }
    public void setOldStatus(DeclarationStatus oldStatus) { this.oldStatus = oldStatus; }

    public DeclarationStatus getNewStatus() { return newStatus; }
    public void setNewStatus(DeclarationStatus newStatus) { this.newStatus = newStatus; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
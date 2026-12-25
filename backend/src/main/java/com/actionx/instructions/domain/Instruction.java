package com.actionx.instructions.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "instructions")
public class Instruction extends BaseEntity {
    private UUID eventId;
    private String account;
    private String selectedOption;
    private BigDecimal quantity;
    @Enumerated(EnumType.STRING)
    private InstructionStatus status;
    private LocalDate instructionDate;
    private LocalDate deadline;

    protected Instruction() {}
    public Instruction(UUID eventId, String account, String selectedOption, BigDecimal quantity, LocalDate deadline) {
        this.eventId = eventId;
        this.account = account;
        this.selectedOption = selectedOption;
        this.quantity = quantity;
        this.deadline = deadline;
        this.instructionDate = LocalDate.now();
        this.status = InstructionStatus.SUBMITTED;
    }
    @jakarta.persistence.Column(name = "client_id")
    private UUID clientId;

    public UUID getClientId() { return clientId; }
    public void setClientId(UUID clientId) { this.clientId = clientId; }
    public UUID getEventId() { return eventId; }
    public String getAccount() { return account; }
    public String getSelectedOption() { return selectedOption; }
    public String getOptionCode() { return selectedOption; }
    public BigDecimal getQuantity() { return quantity; }
    public InstructionStatus getStatus() { return status; }
    public LocalDate getInstructionDate() { return instructionDate; }
    public LocalDate getDeadline() { return deadline; }
    public void accept() { this.status = InstructionStatus.ACCEPTED; }
    public void updateStatus(InstructionStatus status) { this.status = status; }
}

package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.time.LocalDateTime;
import java.util.List;

public class ChecklistExecutionDTO {

    private Long id;
    private Long checklistId;
    private String checklistCode;
    private String checklistInspectorName;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private String observations;
    private ExecutionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ChecklistExecutionPhaseDTO> phases;

    public ChecklistExecutionDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getChecklistId() { return checklistId; }
    public void setChecklistId(Long checklistId) { this.checklistId = checklistId; }
    public String getChecklistCode() { return checklistCode; }
    public void setChecklistCode(String checklistCode) { this.checklistCode = checklistCode; }
    public String getChecklistInspectorName() { return checklistInspectorName; }
    public void setChecklistInspectorName(String checklistInspectorName) { this.checklistInspectorName = checklistInspectorName; }
    public LocalDateTime getStartDateTime() { return startDateTime; }
    public void setStartDateTime(LocalDateTime startDateTime) { this.startDateTime = startDateTime; }
    public LocalDateTime getEndDateTime() { return endDateTime; }
    public void setEndDateTime(LocalDateTime endDateTime) { this.endDateTime = endDateTime; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
    public ExecutionStatus getStatus() { return status; }
    public void setStatus(ExecutionStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<ChecklistExecutionPhaseDTO> getPhases() { return phases; }
    public void setPhases(List<ChecklistExecutionPhaseDTO> phases) { this.phases = phases; }
}

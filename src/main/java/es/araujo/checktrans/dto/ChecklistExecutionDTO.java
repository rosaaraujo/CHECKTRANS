package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class ChecklistExecutionDTO {

    private Long id;
    private Long checklistId;
    private String checklistCode;
    private String checklistName;
    private Integer versionNumber;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private ExecutionStatus status;
    private LocalDateTime createdAt;
    private String createdByName;
    private String updatedByName;
    private LocalDateTime updatedAt;
    private List<ChecklistExecutionPhaseDTO> phases;
    private Long currentInspectionId;
    private Long reopenableInspectionId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getChecklistId() {
        return checklistId;
    }

    public void setChecklistId(Long checklistId) {
        this.checklistId = checklistId;
    }

    public String getChecklistCode() {
        return checklistCode;
    }

    public void setChecklistCode(String checklistCode) {
        this.checklistCode = checklistCode;
    }

    public String getChecklistName() {
        return checklistName;
    }

    public void setChecklistName(String checklistName) {
        this.checklistName = checklistName;
    }

    public Integer getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(Integer versionNumber) {
        this.versionNumber = versionNumber;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(LocalDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public void setEndDateTime(LocalDateTime endDateTime) {
        this.endDateTime = endDateTime;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public void setStatus(ExecutionStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ChecklistExecutionPhaseDTO> getPhases() {
        return phases;
    }

    public void setPhases(List<ChecklistExecutionPhaseDTO> phases) {
        this.phases = phases;
    }

    public Long getCurrentInspectionId() {
        return currentInspectionId;
    }

    public void setCurrentInspectionId(Long currentInspectionId) {
        this.currentInspectionId = currentInspectionId;
    }

    public Long getReopenableInspectionId() {
        return reopenableInspectionId;
    }

    public void setReopenableInspectionId(Long reopenableInspectionId) {
        this.reopenableInspectionId = reopenableInspectionId;
    }

    public ChecklistExecutionPhaseDTO getCurrentInspection() {
        if (phases == null || currentInspectionId == null) {
            return null;
        }
        return phases.stream()
                .filter(phase -> currentInspectionId.equals(phase.getId()))
                .findFirst()
                .orElse(null);
    }

    public int getInspectionCount() {
        return phases == null ? 0 : phases.size();
    }

    public long getCompletedCount() {
        return phases == null ? 0 : phases.stream()
                .filter(ChecklistExecutionPhaseDTO::isCompleted)
                .count();
    }

    public List<String> getInspectors() {
        return phases == null ? List.of() : phases.stream()
                .map(ChecklistExecutionPhaseDTO::getInspectorName)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }

    public String getUpdatedByName() {
        return updatedByName;
    }

    public void setUpdatedByName(String updatedByName) {
        this.updatedByName = updatedByName;
    }

    private String color;

    private String icon;

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}

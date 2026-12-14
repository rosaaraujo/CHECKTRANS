package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.ElementResult;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ChecklistExecutionPhaseDTO {

    private Long id;
    private Long executionId;
    private String code;
    private String name;
    private Integer phaseOrder;
    private String inspectorName;
    private LocalDateTime inspectionDate;
    private LocalDateTime completedAt;
    private String completedByName;
    private String observations;
    private List<ChecklistExecutionHeaderDTO> headers;
    private List<ChecklistExecutionItemDTO> items;

    private List<ElementResult> elements = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExecutionId() {
        return executionId;
    }

    public void setExecutionId(Long executionId) {
        this.executionId = executionId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getPhaseOrder() {
        return phaseOrder;
    }

    public void setPhaseOrder(Integer phaseOrder) {
        this.phaseOrder = phaseOrder;
    }

    public String getInspectorName() {
        return inspectorName;
    }

    public void setInspectorName(String inspectorName) {
        this.inspectorName = inspectorName;
    }

    public LocalDateTime getInspectionDate() {
        return inspectionDate;
    }

    public void setInspectionDate(LocalDateTime inspectionDate) {
        this.inspectionDate = inspectionDate;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public List<ChecklistExecutionHeaderDTO> getHeaders() {
        return headers;
    }

    public void setHeaders(List<ChecklistExecutionHeaderDTO> headers) {
        this.headers = headers;
    }

    public List<ChecklistExecutionItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ChecklistExecutionItemDTO> items) {
        this.items = items;
    }

    public boolean isCompleted() {
        return completedAt != null;
    }

    public List<ElementResult> getElements() {
        return elements;
    }

    public void setElements(List<ElementResult> elements) {
        this.elements = elements;
    }

    public String getCompletedByName() {
        return completedByName;
    }

    public void setCompletedByName(String completedByName) {
        this.completedByName = completedByName;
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

package es.araujo.checktrans.dto;

import java.util.List;

public class ChecklistExecutionPhaseDTO {

    private Long id;
    private Long executionId;
    private String code;
    private String name;
    private Integer phaseOrder;
    private String observations;
    private List<ChecklistExecutionItemDTO> items;

    public ChecklistExecutionPhaseDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getExecutionId() { return executionId; }
    public void setExecutionId(Long executionId) { this.executionId = executionId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getPhaseOrder() { return phaseOrder; }
    public void setPhaseOrder(Integer phaseOrder) { this.phaseOrder = phaseOrder; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
    public List<ChecklistExecutionItemDTO> getItems() { return items; }
    public void setItems(List<ChecklistExecutionItemDTO> items) { this.items = items; }
}

package es.araujo.checktrans.dto;

public class ChecklistExecutionItemDTO {

    private Long id;
    private Long executionPhaseId;
    private String code;
    private String description;
    private Integer itemOrder;
    private String value;
    private String observations;

    public ChecklistExecutionItemDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getExecutionPhaseId() { return executionPhaseId; }
    public void setExecutionPhaseId(Long executionPhaseId) { this.executionPhaseId = executionPhaseId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getItemOrder() { return itemOrder; }
    public void setItemOrder(Integer itemOrder) { this.itemOrder = itemOrder; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
}

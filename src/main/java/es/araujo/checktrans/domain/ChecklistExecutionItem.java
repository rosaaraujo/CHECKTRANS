package es.araujo.checktrans.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "checklist_execution_items")
public class ChecklistExecutionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "execution_phase_id", nullable = false)
    private ChecklistExecutionPhase executionPhase;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "item_order", nullable = false)
    private Integer itemOrder;

    @Column(name = "response_value", columnDefinition = "TEXT")
    private String value;

    @Column(columnDefinition = "TEXT")
    private String observations;

    @Column
    private Boolean required;

    @Column(name = "item_type", length = 20)
    private String itemType;

    @Column(columnDefinition = "TEXT")
    private String options;

    public ChecklistExecutionItem() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ChecklistExecutionPhase getExecutionPhase() { return executionPhase; }
    public void setExecutionPhase(ChecklistExecutionPhase executionPhase) { this.executionPhase = executionPhase; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getItemOrder() { return itemOrder; }
    public void setItemOrder(Integer itemOrder) { this.itemOrder = itemOrder; }
    public Boolean getRequired() { return required; }
    public void setRequired(Boolean required) { this.required = required; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }
}

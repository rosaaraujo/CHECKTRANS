package es.araujo.checktrans.domain;

import jakarta.persistence.Convert;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "checklist_execution_phases")
public class ChecklistExecutionPhase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "execution_id", nullable = false)
    private ChecklistExecution execution;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "phase_order", nullable = false)
    private Integer phaseOrder;

    @Column(columnDefinition = "TEXT")
    private String observations;

    @Column(name = "inspector_name", length = 100)
    private String inspectorName;

    @Column(name = "inspection_date")
    private LocalDateTime inspectionDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "completed_by", length = 50)
    private String completedBy;

    @Convert(converter = ElementResultsConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<ElementResult> elements = new ArrayList<>();

    @OneToMany(mappedBy = "inspection", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("headerOrder ASC")
    private List<ChecklistExecutionHeader> headers = new ArrayList<>();

    @OneToMany(mappedBy = "executionPhase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemOrder ASC")
    private List<ChecklistExecutionItem> items = new ArrayList<>();

    public ChecklistExecutionPhase() {}

    public void addItem(ChecklistExecutionItem item) {
        items.add(item);
        item.setExecutionPhase(this);
    }

    public void removeItem(ChecklistExecutionItem item) {
        items.remove(item);
        item.setExecutionPhase(null);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ChecklistExecution getExecution() { return execution; }
    public void setExecution(ChecklistExecution execution) { this.execution = execution; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getPhaseOrder() { return phaseOrder; }
    public void setPhaseOrder(Integer phaseOrder) { this.phaseOrder = phaseOrder; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
    public List<ChecklistExecutionItem> getItems() { return items; }
    public void setItems(List<ChecklistExecutionItem> items) { this.items = items; }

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

    public void addHeader(ChecklistExecutionHeader header) {
        headers.add(header);
        header.setInspection(this);
    }

    public List<ChecklistExecutionHeader> getHeaders() {
        return headers;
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

    public String getCompletedBy() {
        return completedBy;
    }

    public void setCompletedBy(String completedBy) {
        this.completedBy = completedBy;
    }

    @Column(length = 40)
    private String color;

    @Column(length = 40)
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

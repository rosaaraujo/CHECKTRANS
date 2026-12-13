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
@Table(name = "checklist_execution_headers")
public class ChecklistExecutionHeader {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "execution_phase_id", nullable = false)
    private ChecklistExecutionPhase inspection;

    @Column(name = "header_code", nullable = false, length = 20)
    private String headerCode;

    @Column(name = "header_label", nullable = false, length = 200)
    private String headerLabel;

    @Column(name = "header_type", nullable = false, length = 20)
    private String headerType;

    @Column(name = "header_order", nullable = false)
    private Integer headerOrder;

    @Column
    private Boolean required;

    @Column(columnDefinition = "TEXT")
    private String options;

    @Column(name = "field_value", columnDefinition = "TEXT")
    private String value;

    public ChecklistExecutionHeader() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ChecklistExecutionPhase getInspection() {
        return inspection;
    }

    public void setInspection(ChecklistExecutionPhase inspection) {
        this.inspection = inspection;
    }

    public String getHeaderCode() {
        return headerCode;
    }

    public void setHeaderCode(String headerCode) {
        this.headerCode = headerCode;
    }

    public String getHeaderLabel() {
        return headerLabel;
    }

    public void setHeaderLabel(String headerLabel) {
        this.headerLabel = headerLabel;
    }

    public String getHeaderType() {
        return headerType;
    }

    public void setHeaderType(String headerType) {
        this.headerType = headerType;
    }

    public Integer getHeaderOrder() {
        return headerOrder;
    }

    public void setHeaderOrder(Integer headerOrder) {
        this.headerOrder = headerOrder;
    }

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}

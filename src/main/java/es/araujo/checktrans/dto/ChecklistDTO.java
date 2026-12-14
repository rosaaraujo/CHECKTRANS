package es.araujo.checktrans.dto;

import java.time.LocalDateTime;
import java.util.List;

public class ChecklistDTO {

    private Long id;
    private String name;
    private Integer versionNumber;
    private Integer templateVersionNumber;
    private String code;
    private LocalDateTime createdAt;
    private String createdByName;
    private String updatedByName;
    private LocalDateTime updatedAt;
    private Long templateId;
    private String templateName;
    private List<PhaseGroupDTO> phases;
    private List<ChecklistHeaderValueDTO> headerValues;
    private int headerCount;
    private int phaseCount;
    private int itemCount;

    public ChecklistDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getTemplateName() {
        return templateName;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }

    public List<ChecklistHeaderValueDTO> getHeaderValues() {
        return headerValues;
    }

    public void setHeaderValues(List<ChecklistHeaderValueDTO> headerValues) {
        this.headerValues = headerValues;
    }

    public int getHeaderCount() {
        return headerCount;
    }

    public void setHeaderCount(int headerCount) {
        this.headerCount = headerCount;
    }

    public int getPhaseCount() {
        return phaseCount;
    }

    public void setPhaseCount(int phaseCount) {
        this.phaseCount = phaseCount;
    }

    public int getItemCount() {
        return itemCount;
    }

    public void setItemCount(int itemCount) {
        this.itemCount = itemCount;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(Integer versionNumber) {
        this.versionNumber = versionNumber;
    }

    public Integer getTemplateVersionNumber() {
        return templateVersionNumber;
    }

    public void setTemplateVersionNumber(Integer templateVersionNumber) {
        this.templateVersionNumber = templateVersionNumber;
    }

    public List<PhaseGroupDTO> getPhases() {
        return phases;
    }

    public void setPhases(List<PhaseGroupDTO> phases) {
        this.phases = phases;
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

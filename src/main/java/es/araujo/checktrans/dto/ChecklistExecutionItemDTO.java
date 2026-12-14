package es.araujo.checktrans.dto;

import java.util.Arrays;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ChecklistExecutionItemDTO {

    private Long id;
    private Long executionPhaseId;
    private String code;
    private String description;
    private Integer itemOrder;
    private String itemType;
    private String options;
    private Boolean required;
    private String value;
    private String observations;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExecutionPhaseId() {
        return executionPhaseId;
    }

    public void setExecutionPhaseId(Long executionPhaseId) {
        this.executionPhaseId = executionPhaseId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getItemOrder() {
        return itemOrder;
    }

    public void setItemOrder(Integer itemOrder) {
        this.itemOrder = itemOrder;
    }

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

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public String getDisplayValue() {
        if (value != null && "DATE".equals(itemType)) {
            return LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        return value;
    }

    public boolean isYesNo() {
        return itemType == null || "YES_NO_NA".equals(itemType);
    }

    public List<String> getOptionList() {
        if (options == null) {
            return List.of();
        }
        return Arrays.stream(options.split("-"))
                .map(String::trim)
                .filter(option -> !option.isEmpty())
                .toList();
    }

    public String getCoordinates() {
        String[] parts = location();
        return parts == null ? null : parts[0] + ", " + parts[1];
    }

    public String getAccuracy() {
        String[] parts = location();
        return parts == null ? null : parts[2];
    }

    public String getMapUrl() {
        String[] parts = location();
        return parts == null ? null : "https://www.openstreetmap.org/?mlat=" + parts[0] + "&mlon=" + parts[1]
                + "#map=17/" + parts[0] + "/" + parts[1];
    }

    private String[] location() {
        return "GPS".equals(itemType) && value != null ? value.split(",") : null;
    }
}

package es.araujo.checktrans.dto;

import java.time.LocalDate;
import java.util.List;

public class ChecklistExecutionHeaderDTO {

    private Long id;
    private String headerCode;
    private String headerLabel;
    private String headerType;
    private Boolean required;
    private String options;
    private String value;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public List<String> getOptionList() {
        if (options == null) {
            return List.of();
        }
        return options.lines()
                .map(String::trim)
                .filter(option -> !option.isEmpty())
                .toList();
    }

    public String getDisplayValue() {
        if (value != null && "DATE".equals(headerType)) {
            LocalDate date = LocalDate.parse(value);
            return String.format("%02d/%02d/%d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
        }
        return value;
    }
}

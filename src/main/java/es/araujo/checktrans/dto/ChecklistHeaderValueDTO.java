package es.araujo.checktrans.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ChecklistHeaderValueDTO {

    private Long id;
    private Long headerId;
    private String headerCode;
    private String headerLabel;
    private String headerType;
    private String value;
    private Integer headerOrder;

    private Boolean required;
    private String options;

    public ChecklistHeaderValueDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getHeaderId() {
        return headerId;
    }

    public void setHeaderId(Long headerId) {
        this.headerId = headerId;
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

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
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
        if (value == null || !"DATE".equals(headerType)) {
            return value;
        }
        return LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }
}

package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChecklistTemplateItemCreateDTO {

    @NotBlank(message = "{item.code.required}")
    @Size(max = 20, message = "{item.code.max}")
    private String code;

    @NotBlank(message = "{item.description.required}")
    @Size(max = 500, message = "{item.description.max}")
    private String description;

    @NotBlank(message = "{item.type.required}")
    private String itemType;

    private Boolean required = false;

    @Size(max = 4000, message = "{item.options.max}")
    private String options;

    public ChecklistTemplateItemCreateDTO() {
        this.required = true;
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

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required != null && required;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }
}

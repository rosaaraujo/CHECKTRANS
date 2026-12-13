package es.araujo.checktrans.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class ChecklistCreateDTO {

    @NotBlank(message = "{checklist.code.required}")
    @Size(max = 20, message = "{checklist.code.max}")
    private String code;

    @Size(max = 200, message = "{checklist.name.max}")
    private String name;

    private Long templateId;

    @Valid
    private List<ChecklistItemDTO> items = new ArrayList<>();

    public ChecklistCreateDTO() {
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public List<ChecklistItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ChecklistItemDTO> items) {
        this.items = items;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}

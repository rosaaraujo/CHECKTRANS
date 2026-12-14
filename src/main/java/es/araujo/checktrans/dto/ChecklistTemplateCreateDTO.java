package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class ChecklistTemplateCreateDTO implements EditableContent {

    @NotBlank(message = "{template.code.required}")
    @Size(max = 20, message = "{template.code.max}")
    private String code;

    @NotBlank(message = "{template.name.required}")
    @Size(max = 200, message = "{template.name.max}")
    private String name;

    @Size(max = 4000, message = "{template.description.max}")
    private String description;

    private Long baseVersionId;

    @NotNull
    private List<@NotNull @Valid ChecklistTemplateHeaderCreateDTO> headers = new ArrayList<>();

    @NotNull
    private List<@NotNull @Valid ChecklistPhaseCreateDTO> phases = new ArrayList<>();

    public ChecklistTemplateCreateDTO() {
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getBaseVersionId() {
        return baseVersionId;
    }

    public void setBaseVersionId(Long baseVersionId) {
        this.baseVersionId = baseVersionId;
    }

    public List<ChecklistTemplateHeaderCreateDTO> getHeaders() {
        return headers;
    }

    public void setHeaders(List<ChecklistTemplateHeaderCreateDTO> headers) {
        this.headers = headers;
    }

    public List<ChecklistPhaseCreateDTO> getPhases() {
        return phases;
    }

    public void setPhases(List<ChecklistPhaseCreateDTO> phases) {
        this.phases = phases;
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

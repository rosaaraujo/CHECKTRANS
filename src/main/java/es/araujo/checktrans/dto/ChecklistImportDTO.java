package es.araujo.checktrans.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class ChecklistImportDTO implements EditableContent {

    @NotBlank(message = "{checklist.code.required}")
    @Size(max = 20, message = "{checklist.code.max}")
    private String code;

    @Size(max = 200, message = "{checklist.name.max}")
    private String name;

    private String templateCode;

    @NotNull
    private List<@NotNull @Valid ChecklistTemplateHeaderCreateDTO> headers = new ArrayList<>();

    @NotNull
    private List<@NotNull @Valid ChecklistPhaseCreateDTO> phases = new ArrayList<>();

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

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    @Override
    public List<ChecklistTemplateHeaderCreateDTO> getHeaders() {
        return headers;
    }

    public void setHeaders(List<ChecklistTemplateHeaderCreateDTO> headers) {
        this.headers = headers;
    }

    @Override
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

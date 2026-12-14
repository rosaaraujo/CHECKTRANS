package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class ChecklistPhaseCreateDTO {

    @NotBlank(message = "{phase.code.required}")
    @Size(max = 20, message = "{phase.code.max}")
    private String code;

    @NotBlank(message = "{phase.name.required}")
    @Size(max = 200, message = "{phase.name.max}")
    private String name;

    @Size(max = 4000, message = "{phase.description.max}")
    private String description;

    @NotNull
    private List<@NotNull @Valid ChecklistTemplateItemCreateDTO> items = new ArrayList<>();

    @NotNull
    private List<@NotNull @Valid ElementDTO> elements = new ArrayList<>();

    public ChecklistPhaseCreateDTO() {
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

    public List<ChecklistTemplateItemCreateDTO> getItems() {
        return items;
    }

    public void setItems(List<ChecklistTemplateItemCreateDTO> items) {
        this.items = items;
    }

    public List<ElementDTO> getElements() {
        return elements;
    }

    public void setElements(List<ElementDTO> elements) {
        this.elements = elements;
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

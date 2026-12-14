package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.ElementDefinition;
import java.util.ArrayList;
import java.util.List;

public class PhaseGroupDTO {

    private Integer phaseOrder;
    private String phaseName;
    private List<ChecklistItemDTO> items;

    private List<ElementDefinition> elements = new ArrayList<>();

    public PhaseGroupDTO() {
    }

    public PhaseGroupDTO(Integer phaseOrder, String phaseName, List<ChecklistItemDTO> items) {
        this.phaseOrder = phaseOrder;
        this.phaseName = phaseName;
        this.items = items;
    }

    public Integer getPhaseOrder() {
        return phaseOrder;
    }

    public void setPhaseOrder(Integer phaseOrder) {
        this.phaseOrder = phaseOrder;
    }

    public String getPhaseName() {
        return phaseName;
    }

    public void setPhaseName(String phaseName) {
        this.phaseName = phaseName;
    }

    public List<ChecklistItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ChecklistItemDTO> items) {
        this.items = items;
    }

    public PhaseGroupDTO(Integer phaseOrder, String phaseName, List<ChecklistItemDTO> items,
                         List<ElementDefinition> elements) {
        this(phaseOrder, phaseName, items);
        this.elements = elements;
    }

    public List<ElementDefinition> getElements() {
        return elements;
    }

    public void setElements(List<ElementDefinition> elements) {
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

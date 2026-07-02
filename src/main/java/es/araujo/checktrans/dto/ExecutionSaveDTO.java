package es.araujo.checktrans.dto;

import java.util.List;

public class ExecutionSaveDTO {

    private String observations;
    private List<ItemForm> items;

    public ExecutionSaveDTO() {}

    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
    public List<ItemForm> getItems() { return items; }
    public void setItems(List<ItemForm> items) { this.items = items; }

    public static class ItemForm {
        private Long itemId;
        private String value;
        private String observations;
        private Long phaseId;
        private String phaseObservations;

        public ItemForm() {}

        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
        public String getObservations() { return observations; }
        public void setObservations(String observations) { this.observations = observations; }
        public Long getPhaseId() { return phaseId; }
        public void setPhaseId(Long phaseId) { this.phaseId = phaseId; }
        public String getPhaseObservations() { return phaseObservations; }
        public void setPhaseObservations(String phaseObservations) { this.phaseObservations = phaseObservations; }
    }
}

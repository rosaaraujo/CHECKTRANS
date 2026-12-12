package es.araujo.checktrans.dto;

import java.util.Map;

public class ExecutionSaveDTO {

    private String observations;
    private Map<Long, ItemForm> items;
    private Map<Long, String> phaseObservations;

    public ExecutionSaveDTO() {}

    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }

    public Map<Long, ItemForm> getItems() { return items; }
    public void setItems(Map<Long, ItemForm> items) { this.items = items; }

    public Map<Long, String> getPhaseObservations() { return phaseObservations; }
    public void setPhaseObservations(Map<Long, String> phaseObservations) { this.phaseObservations = phaseObservations; }

    public static class ItemForm {
        private String value;
        private String observations;

        public ItemForm() {}

        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }

        public String getObservations() { return observations; }
        public void setObservations(String observations) { this.observations = observations; }
    }
}

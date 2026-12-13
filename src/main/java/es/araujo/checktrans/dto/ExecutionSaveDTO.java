package es.araujo.checktrans.dto;

import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;

public class ExecutionSaveDTO {

    private String inspectorName;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime inspectionDate;

    private String observations;
    private Map<Long, String> headers;
    private Map<Long, ItemForm> items;

    public String getInspectorName() {
        return inspectorName;
    }

    public void setInspectorName(String inspectorName) {
        this.inspectorName = inspectorName;
    }

    public LocalDateTime getInspectionDate() {
        return inspectionDate;
    }

    public void setInspectionDate(LocalDateTime inspectionDate) {
        this.inspectionDate = inspectionDate;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public Map<Long, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<Long, String> headers) {
        this.headers = headers;
    }

    public Map<Long, ItemForm> getItems() {
        return items;
    }

    public void setItems(Map<Long, ItemForm> items) {
        this.items = items;
    }

    public static class ItemForm {
        private String value;
        private String observations;

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getObservations() {
            return observations;
        }

        public void setObservations(String observations) {
            this.observations = observations;
        }
    }
}

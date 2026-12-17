package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InspectionPatchDTO {

    @NotNull(message = "El id de la ejecuci\u00f3n es obligatorio")
    private Long id;

    @NotBlank(message = "El c\u00f3digo de la inspecci\u00f3n es obligatorio")
    private String inspection;

    private LocalDateTime updatedAt;

    private Optional<String> inspector;

    private Optional<LocalDateTime> date;

    private Optional<String> observations;

    private Map<String, String> headers;

    private Map<String, ItemPatch> items;

    private Map<String, ElementPatch> elements;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInspection() {
        return inspection;
    }

    public void setInspection(String inspection) {
        this.inspection = inspection;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Optional<String> getInspector() {
        return inspector;
    }

    public void setInspector(Optional<String> inspector) {
        this.inspector = inspector;
    }

    public Optional<LocalDateTime> getDate() {
        return date;
    }

    public void setDate(Optional<LocalDateTime> date) {
        this.date = date;
    }

    public Optional<String> getObservations() {
        return observations;
    }

    public void setObservations(Optional<String> observations) {
        this.observations = observations;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public Map<String, ItemPatch> getItems() {
        return items;
    }

    public void setItems(Map<String, ItemPatch> items) {
        this.items = items;
    }

    public Map<String, ElementPatch> getElements() {
        return elements;
    }

    public void setElements(Map<String, ElementPatch> elements) {
        this.elements = elements;
    }

    public record LocationPatch(Double latitude, Double longitude, Double accuracy) {
    }

    public static class ItemPatch {

        private Optional<String> value;

        private Optional<LocationPatch> location;

        private Optional<String> observations;

        public Optional<String> getValue() {
            return value;
        }

        public void setValue(Optional<String> value) {
            this.value = value;
        }

        public Optional<LocationPatch> getLocation() {
            return location;
        }

        public void setLocation(Optional<LocationPatch> location) {
            this.location = location;
        }

        public Optional<String> getObservations() {
            return observations;
        }

        public void setObservations(Optional<String> observations) {
            this.observations = observations;
        }
    }

    public static class ElementPatch {

        private Optional<String> quantity;

        private List<Map<String, String>> units;

        public Optional<String> getQuantity() {
            return quantity;
        }

        public void setQuantity(Optional<String> quantity) {
            this.quantity = quantity;
        }

        public List<Map<String, String>> getUnits() {
            return units;
        }

        public void setUnits(List<Map<String, String>> units) {
            this.units = units;
        }
    }
}

package es.araujo.checktrans.dto;

import java.util.HashMap;
import java.util.Map;

public class ChecklistHeaderSaveDTO {

    private Map<Long, String> values = new HashMap<>();

    public Map<Long, String> getValues() {
        return values;
    }

    public void setValues(Map<Long, String> values) {
        this.values = values;
    }
}

package es.araujo.checktrans.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record ElementResult(String name, List<CharacteristicDefinition> characteristics, Integer quantity,
                            List<List<String>> values) {

    public String value(int unit, int characteristic) {
        if (unit >= values.size() || characteristic >= values.get(unit).size()) {
            return null;
        }
        return values.get(unit).get(characteristic);
    }

    public String display(int unit, int characteristic) {
        String value = value(unit, characteristic);
        if (value != null && "DATE".equals(characteristics.get(characteristic).type())) {
            return LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        return value;
    }
}

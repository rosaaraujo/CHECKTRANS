package es.araujo.checktrans.domain;

import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.persistence.Converter;
import java.util.List;

@Converter
public class ElementResultsConverter extends JsonListConverter<ElementResult> {

    public ElementResultsConverter() {
        super(new TypeReference<List<ElementResult>>() {
        });
    }
}

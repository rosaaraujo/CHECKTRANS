package es.araujo.checktrans.domain;

import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.persistence.Converter;
import java.util.List;

@Converter
public class ElementDefinitionsConverter extends JsonListConverter<ElementDefinition> {

    public ElementDefinitionsConverter() {
        super(new TypeReference<List<ElementDefinition>>() {
        });
    }
}

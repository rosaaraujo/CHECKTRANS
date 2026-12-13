package es.araujo.checktrans.domain;

import java.util.List;

public record ElementDefinition(String name, List<CharacteristicDefinition> characteristics) {
}

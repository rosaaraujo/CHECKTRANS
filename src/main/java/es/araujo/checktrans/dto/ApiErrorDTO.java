package es.araujo.checktrans.dto;

import java.util.Map;

public record ApiErrorDTO(String message, Map<String, String> errors) {
}

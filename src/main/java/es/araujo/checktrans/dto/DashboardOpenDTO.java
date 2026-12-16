package es.araujo.checktrans.dto;

import java.time.LocalDateTime;

public record DashboardOpenDTO(Long id, String code, String name, LocalDateTime start) {
}

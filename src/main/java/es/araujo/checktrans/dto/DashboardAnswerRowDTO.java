package es.araujo.checktrans.dto;

public record DashboardAnswerRowDTO(Long checklistId, String listCode, String phase, String item, String answer,
                                    Long total, Long lastItemId) {
}

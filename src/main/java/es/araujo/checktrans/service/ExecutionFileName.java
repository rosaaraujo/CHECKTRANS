package es.araujo.checktrans.service;

import es.araujo.checktrans.dto.ChecklistExecutionDTO;

final class ExecutionFileName {

    private ExecutionFileName() {
    }

    static String of(ChecklistExecutionDTO execution, String extension) {
        return execution.getChecklistCode().replaceAll("[^A-Za-z0-9-]", "_")
                + "_" + (execution.getId() == null ? "muestra" : execution.getId())
                + "_" + execution.getStartDateTime().toLocalDate()
                + extension;
    }
}

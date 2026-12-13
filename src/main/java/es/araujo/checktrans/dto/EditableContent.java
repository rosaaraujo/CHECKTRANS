package es.araujo.checktrans.dto;

import java.util.List;

public interface EditableContent {

    List<ChecklistTemplateHeaderCreateDTO> getHeaders();

    List<ChecklistPhaseCreateDTO> getPhases();
}

package es.araujo.checktrans.controller;

import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.dto.ImportResultDTO;
import es.araujo.checktrans.service.ChecklistTemplateService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ImportController {

    private final ChecklistTemplateService templateService;

    private final ChecklistService checklistService;

    public ImportController(ChecklistTemplateService templateService, ChecklistService checklistService) {
        this.templateService = templateService;
        this.checklistService = checklistService;
    }

    @PostMapping("/templates")
    public ResponseEntity<ImportResultDTO> createTemplate(@Valid @RequestBody ChecklistTemplateCreateDTO createDTO) {
        ChecklistTemplateDTO created = templateService.create(createDTO);
        return created("/templates/", created.getId(), created.getCode());
    }

    @PostMapping("/checklists")
    public ResponseEntity<ImportResultDTO> createChecklist(@Valid @RequestBody ChecklistImportDTO importDTO) {
        ChecklistDTO created = checklistService.createFromImport(importDTO);
        return created("/checklists/", created.getId(), created.getCode());
    }

    private ResponseEntity<ImportResultDTO> created(String path, Long id, String code) {
        String url = path + id;
        return ResponseEntity.created(URI.create(url)).body(new ImportResultDTO(id, code, url));
    }
}

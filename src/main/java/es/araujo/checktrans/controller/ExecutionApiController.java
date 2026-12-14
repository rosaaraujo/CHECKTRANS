package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.ExecutionCreateDTO;
import es.araujo.checktrans.dto.ExecutionViewDTO;
import es.araujo.checktrans.service.ChecklistExecutionService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ExecutionApiController {

    private final ChecklistExecutionService executionService;

    public ExecutionApiController(ChecklistExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/crearEjecucion")
    public ResponseEntity<ExecutionViewDTO> create(@Valid @RequestBody ExecutionCreateDTO createDTO) {
        ExecutionViewDTO created = ExecutionViewDTO.from(executionService.createWithHeaders(createDTO));
        return ResponseEntity.created(URI.create("/api/verEjecucion?id=" + created.id())).body(created);
    }

    @GetMapping(value = "/verFoto", produces = MediaType.IMAGE_JPEG_VALUE)
    public byte[] photo(@RequestParam("id") Long id) {
        return executionService.findPhoto(id);
    }

    @GetMapping("/verEjecucion")
    public ExecutionViewDTO view(@RequestParam("id") Long id) {
        return ExecutionViewDTO.from(executionService.findById(id));
    }
}

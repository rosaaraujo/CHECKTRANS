package es.araujo.checktrans.controller;

import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ApiPageDTO;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionCreateDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.dto.ExecutionSummaryDTO;
import es.araujo.checktrans.dto.ExecutionViewDTO;
import es.araujo.checktrans.dto.InspectionCompleteDTO;
import es.araujo.checktrans.dto.InspectionPatchDTO;
import es.araujo.checktrans.exception.InvalidParameterException;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.service.ExecutionExcelService;
import es.araujo.checktrans.service.ExecutionPdfService;
import es.araujo.checktrans.service.InspectionApiService;
import es.araujo.checktrans.service.PdfLayoutService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ExecutionApiController {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "startDateTime", "id");

    private final ChecklistExecutionService executionService;

    private final InspectionApiService inspectionService;

    private final PdfLayoutService layoutService;

    private final ExecutionPdfService pdfService;

    private final ExecutionExcelService excelService;

    public ExecutionApiController(ChecklistExecutionService executionService, InspectionApiService inspectionService,
                                  PdfLayoutService layoutService, ExecutionPdfService pdfService,
                                  ExecutionExcelService excelService) {
        this.executionService = executionService;
        this.inspectionService = inspectionService;
        this.layoutService = layoutService;
        this.pdfService = pdfService;
        this.excelService = excelService;
    }

    @GetMapping("/buscarEjecuciones")
    public ApiPageDTO<ExecutionSummaryDTO> search(
            @RequestParam(required = false) String text,
            @RequestParam(required = false) String inspector,
            @RequestParam(required = false) ExecutionStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long checklistId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidParameterException("from", "es posterior a 'to'");
        }
        Page<ChecklistExecutionDTO> executions = executionService.search(
                new ExecutionFilterDTO(text, inspector, status, from, to, checklistId),
                ApiPageDTO.request(page, size, NEWEST_FIRST));
        Set<Long> designed = layoutService.findDesigned(executions.stream()
                .map(ChecklistExecutionDTO::getChecklistId)
                .distinct()
                .toList());
        return ApiPageDTO.from(executions, execution -> ExecutionSummaryDTO.from(execution,
                designed.contains(execution.getChecklistId())));
    }

    @GetMapping("/descargarPdf")
    public ResponseEntity<byte[]> pdf(@RequestParam Long id, @RequestParam(defaultValue = "basico") String tipo) {
        return FileResponse.of(switch (tipo) {
            case "basico" -> pdfService.basic(id);
            case "avanzado" -> pdfService.advanced(id);
            default -> throw new InvalidParameterException("tipo", "use 'basico' o 'avanzado'");
        });
    }

    @GetMapping("/descargarExcel")
    public ResponseEntity<byte[]> excel(@RequestParam List<Long> ids) {
        return FileResponse.of(excelService.exportComplete(ids));
    }

    @PostMapping("/crearEjecucion")
    public ResponseEntity<ExecutionViewDTO> create(@Valid @RequestBody ExecutionCreateDTO createDTO) {
        ExecutionViewDTO created = ExecutionViewDTO.from(executionService.createWithHeaders(createDTO));
        return ResponseEntity.created(URI.create("/api/verEjecucion?id=" + created.id())).body(created);
    }

    @PostMapping("/guardarInspeccion")
    public ExecutionViewDTO save(@Valid @RequestBody InspectionPatchDTO patch) {
        return ExecutionViewDTO.from(inspectionService.save(patch));
    }

    @PostMapping("/completarInspeccion")
    public ExecutionViewDTO complete(@Valid @RequestBody InspectionCompleteDTO completeDTO) {
        return ExecutionViewDTO.from(inspectionService.complete(completeDTO));
    }

    @PostMapping("/adjuntarFoto")
    public ExecutionViewDTO attachPhoto(@RequestParam Long id, @RequestParam String inspection,
                                        @RequestParam String item, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        if (!MediaType.IMAGE_JPEG_VALUE.equalsIgnoreCase(request.getContentType())) {
            throw new HttpMediaTypeNotSupportedException((MediaType) null, List.of(MediaType.IMAGE_JPEG));
        }
        byte[] content = request.getInputStream().readNBytes(ChecklistExecutionPhoto.MAX_BYTES + 1);
        return ExecutionViewDTO.from(inspectionService.attachPhoto(id, inspection, item, content));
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

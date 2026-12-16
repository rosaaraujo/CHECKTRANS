package es.araujo.checktrans.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExcelFileDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.dto.PdfFileDTO;
import es.araujo.checktrans.exception.ExcelExportException;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.InvalidStatusTransitionException;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.service.ExecutionExcelService;
import es.araujo.checktrans.service.ExecutionPdfService;
import es.araujo.checktrans.service.PdfLayoutService;
import es.araujo.checktrans.service.UserService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/executions")
public class ChecklistExecutionController {

    private static final Logger log = LoggerFactory.getLogger(ChecklistExecutionController.class);

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ChecklistExecutionService executionService;

    private final ExecutionPdfService pdfService;

    private final ExecutionExcelService excelService;

    private final UserService userService;

    private final PdfLayoutService layoutService;

    public ChecklistExecutionController(ChecklistExecutionService executionService, ExecutionPdfService pdfService,
                                        ExecutionExcelService excelService, UserService userService, PdfLayoutService layoutService) {
        this.executionService = executionService;
        this.pdfService = pdfService;
        this.excelService = excelService;
        this.userService = userService;
        this.layoutService = layoutService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(required = false) String text,
                       @RequestParam(required = false) String inspector,
                       @RequestParam(required = false) ExecutionStatus status,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(required = false) Long checklistId,
                       Model model) {
        ExecutionFilterDTO filter = new ExecutionFilterDTO(text, inspector, status, from, to, checklistId);
        Page<ChecklistExecutionDTO> executions = executionService.search(filter,
                PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("executions", executions);
        model.addAttribute("filter", filter);
        model.addAttribute("statuses", ExecutionStatus.values());
        model.addAttribute("lists", executionService.findLists());
        model.addAttribute("maxExcel", ExecutionExcelService.MAX_EXECUTIONS);
        model.addAttribute("designed", layoutService.findDesigned(executions.stream()
                .map(ChecklistExecutionDTO::getChecklistId)
                .distinct()
                .toList()));
        return "execution/list";
    }

    @GetMapping("/ids")
    @ResponseBody
    public List<Long> ids(@RequestParam(required = false) String text,
                          @RequestParam(required = false) String inspector,
                          @RequestParam(required = false) ExecutionStatus status,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          @RequestParam(required = false) Long checklistId) {
        return executionService.findIds(new ExecutionFilterDTO(text, inspector, status, from, to, checklistId),
                ExecutionExcelService.MAX_EXECUTIONS);
    }

    @GetMapping("/excel")
    public Object excel(@RequestParam(defaultValue = "") List<Long> ids, RedirectAttributes redirectAttributes) {
        try {
            ExcelFileDTO excel = excelService.export(ids);
            return download(excel.name(), excel.content(), XLSX);
        } catch (ExcelExportException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/executions";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ChecklistExecutionDTO execution = executionService.findById(id);
        model.addAttribute("execution", execution);
        model.addAttribute("designed", !layoutService.findDesigned(List.of(execution.getChecklistId())).isEmpty());
        if (hasRole("ADMIN") || hasRole("INSPECTOR")) {
            model.addAttribute("userName", currentUserName());
            model.addAttribute("inspectorLocked", hasRole("INSPECTOR"));
        }
        return "execution/detail";
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        return download(pdfService.basic(id));
    }

    @GetMapping("/{id}/pdf/advanced")
    public ResponseEntity<byte[]> advancedPdf(@PathVariable Long id) {
        return download(pdfService.advanced(id));
    }

    private static ResponseEntity<byte[]> download(PdfFileDTO pdf) {
        return download(pdf.name(), pdf.content(), MediaType.APPLICATION_PDF);
    }

    private static ResponseEntity<byte[]> download(String name, byte[] content, MediaType type) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(content);
    }

    @PostMapping("/start/{checklistId}")
    public String start(@PathVariable Long checklistId,
                        @RequestParam(defaultValue = "false") boolean nueva,
                        RedirectAttributes redirectAttributes) {
        try {
            ChecklistExecutionDTO execution = nueva
                    ? executionService.startNewExecution(checklistId)
                    : executionService.startExecution(checklistId);
            redirectAttributes.addFlashAttribute("success", nueva
                    ? "Ejecuci\u00f3n nueva iniciada"
                    : "Ejecuci\u00f3n en curso abierta correctamente");
            return "redirect:/executions/" + execution.getId();
        } catch (InspectionRejectedException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/checklists/" + checklistId;
        }
    }

    @PostMapping("/{id}/inspections/{inspectionId}/save")
    public String save(@PathVariable Long id,
                       @PathVariable Long inspectionId,
                       @ModelAttribute ExecutionSaveDTO saveDTO,
                       RedirectAttributes redirectAttributes) {
        assignInspector(saveDTO);
        return apply(id, redirectAttributes, "Progreso guardado correctamente",
                () -> executionService.saveInspection(id, inspectionId, saveDTO));
    }

    @PostMapping("/{id}/inspections/{inspectionId}/complete")
    public String complete(@PathVariable Long id,
                           @PathVariable Long inspectionId,
                           @ModelAttribute ExecutionSaveDTO saveDTO,
                           RedirectAttributes redirectAttributes) {
        assignInspector(saveDTO);
        return apply(id, redirectAttributes, "Inspecci\u00f3n completada correctamente", () -> {
            executionService.saveInspection(id, inspectionId, saveDTO);
            executionService.completeInspection(id, inspectionId);
        });
    }

    @PostMapping("/{id}/inspections/{inspectionId}/items/{itemId}/photo")
    public ResponseEntity<Map<String, String>> attachPhoto(@PathVariable Long id,
                                                           @PathVariable Long inspectionId,
                                                           @PathVariable Long itemId,
                                                           @RequestParam("file") MultipartFile file)
            throws IOException {
        try {
            Long photoId = executionService.attachPhoto(id, inspectionId, itemId, file.getBytes());
            return ResponseEntity.ok(Map.of("url", "/executions/photos/" + photoId));
        } catch (ExecutionClosedException | InspectionRejectedException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/inspections/{inspectionId}/items/{itemId}/photo/delete")
    public ResponseEntity<Map<String, String>> removePhoto(@PathVariable Long id,
                                                           @PathVariable Long inspectionId,
                                                           @PathVariable Long itemId) {
        try {
            executionService.removePhoto(id, inspectionId, itemId);
            return ResponseEntity.ok(Map.of());
        } catch (ExecutionClosedException | InspectionRejectedException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/inspections/{inspectionId}/items/{itemId}/location")
    public ResponseEntity<Map<String, String>> saveLocation(@PathVariable Long id,
                                                            @PathVariable Long inspectionId,
                                                            @PathVariable Long itemId,
                                                            @RequestParam double latitude,
                                                            @RequestParam double longitude,
                                                            @RequestParam double accuracy) {
        try {
            String value = executionService.saveLocation(id, inspectionId, itemId, latitude, longitude, accuracy);
            return ResponseEntity.ok(Map.of("value", value));
        } catch (ExecutionClosedException | InspectionRejectedException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/inspections/{inspectionId}/items/{itemId}/location/delete")
    public ResponseEntity<Map<String, String>> removeLocation(@PathVariable Long id,
                                                              @PathVariable Long inspectionId,
                                                              @PathVariable Long itemId) {
        try {
            executionService.removeLocation(id, inspectionId, itemId);
            return ResponseEntity.ok(Map.of());
        } catch (ExecutionClosedException | InspectionRejectedException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping(value = "/photos/{photoId}", produces = MediaType.IMAGE_JPEG_VALUE)
    @ResponseBody
    public byte[] photo(@PathVariable Long photoId) {
        return executionService.findPhoto(photoId);
    }

    @PostMapping("/{id}/reopen")
    public String reopen(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return apply(id, redirectAttributes, "Inspecci\u00f3n reabierta", () -> executionService.reopen(id));
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam ExecutionStatus status,
                               RedirectAttributes redirectAttributes) {
        return apply(id, redirectAttributes, "Estado actualizado correctamente",
                () -> executionService.updateStatus(id, status));
    }

    private void assignInspector(ExecutionSaveDTO saveDTO) {
        if (hasRole("INSPECTOR")) {
            saveDTO.setInspectorName(currentUserName());
        }
    }

    private String currentUserName() {
        return userService.findFullName(SecurityContextHolder.getContext().getAuthentication().getName());
    }

    private boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private String apply(Long id, RedirectAttributes redirectAttributes, String success, Runnable action) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("success", success);
        } catch (ExecutionClosedException | InspectionRejectedException | InvalidStatusTransitionException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/executions/" + id;
    }
}

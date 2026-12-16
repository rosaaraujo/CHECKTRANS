package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.PdfFileDTO;
import es.araujo.checktrans.dto.PdfLayoutCopyDTO;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.dto.PdfLayoutImageDTO;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ExecutionPdfService;
import es.araujo.checktrans.service.PdfLayoutChangeService;
import es.araujo.checktrans.service.PdfLayoutCopyService;
import es.araujo.checktrans.service.PdfLayoutService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/checklists/{id}/pdf-layout")
public class PdfLayoutController {

    private static final byte PNG_FIRST_BYTE = (byte) 0x89;

    private static final String VIEW = "checklist/pdf-layout";

    private final PdfLayoutService layoutService;

    private final ChecklistService checklistService;

    private final ExecutionPdfService pdfService;

    private final PdfLayoutCopyService copyService;

    private final PdfLayoutChangeService changeService;

    public PdfLayoutController(PdfLayoutService layoutService, ChecklistService checklistService,
                               ExecutionPdfService pdfService, PdfLayoutCopyService copyService,
                               PdfLayoutChangeService changeService) {
        this.layoutService = layoutService;
        this.checklistService = checklistService;
        this.pdfService = pdfService;
        this.copyService = copyService;
        this.changeService = changeService;
    }

    @GetMapping
    public String show(@PathVariable Long id, Model model) {
        return form(id, layoutService.find(id), model);
    }

    @PostMapping
    public String save(@PathVariable Long id, @RequestParam int revision, @RequestParam String content,
                       Model model, RedirectAttributes redirectAttributes) {
        PdfLayoutDTO layout = new PdfLayoutDTO(revision, content);
        try {
            layoutService.save(id, layout);
        } catch (PdfLayoutException e) {
            model.addAttribute("formError", e.getMessage());
            return form(id, layout, model);
        }
        redirectAttributes.addFlashAttribute("success", "Diseño del PDF guardado");
        return "redirect:/checklists/" + id + "/pdf-layout";
    }

    @PostMapping("/copy")
    public String copy(@PathVariable Long id, @RequestParam Long sourceId, Model model) {
        try {
            PdfLayoutCopyDTO copy = copyService.copy(id, sourceId);
            model.addAttribute("copy", copy);
            return form(id, copy.layout(), model);
        } catch (PdfLayoutException e) {
            model.addAttribute("copyError", e.getMessage());
            return form(id, layoutService.find(id), model);
        }
    }

    @PostMapping("/preview")
    public ResponseEntity<byte[]> preview(@PathVariable Long id, @RequestParam String content) {
        try {
            PdfFileDTO pdf = pdfService.preview(id, content);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.inline().filename("vista-previa.pdf").build().toString())
                    .body(pdf.content());
        } catch (PdfLayoutException | InspectionRejectedException e) {
            return ResponseEntity.badRequest()
                    .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                    .body(e.getMessage().getBytes(StandardCharsets.UTF_8));
        }
    }

    @PostMapping("/images")
    public ResponseEntity<Map<String, Object>> addImage(@PathVariable Long id,
                                                        @RequestParam("file") MultipartFile file)
            throws IOException {
        try {
            PdfLayoutImageDTO image = layoutService.addImage(id, file.getBytes());
            return ResponseEntity.ok(Map.of("id", image.id(), "width", image.width(), "height", image.height()));
        } catch (PdfLayoutException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/images/{imageId}")
    public ResponseEntity<byte[]> image(@PathVariable Long id, @PathVariable Long imageId) {
        byte[] content = layoutService.findImage(id, imageId);
        boolean png = content[0] == PNG_FIRST_BYTE;
        return ResponseEntity.ok().contentType(png ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG).body(content);
    }

    private String form(Long id, PdfLayoutDTO layout, Model model) {
        model.addAttribute("checklist", checklistService.findById(id));
        model.addAttribute("pdfLayout", layout);
        model.addAttribute("groups", layoutService.findParts(id));
        model.addAttribute("changes", changeService.find(id).orElse(null));
        model.addAttribute("sources", copyService.findSources(id));
        return VIEW;
    }
}

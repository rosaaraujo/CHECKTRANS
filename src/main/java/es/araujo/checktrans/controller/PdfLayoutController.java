package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.PdfFileDTO;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ExecutionPdfService;
import es.araujo.checktrans.service.PdfLayoutService;
import java.nio.charset.StandardCharsets;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/checklists/{id}/pdf-layout")
public class PdfLayoutController {

    private static final String VIEW = "checklist/pdf-layout";

    private final PdfLayoutService layoutService;

    private final ChecklistService checklistService;

    private final ExecutionPdfService pdfService;

    public PdfLayoutController(PdfLayoutService layoutService, ChecklistService checklistService,
                               ExecutionPdfService pdfService) {
        this.layoutService = layoutService;
        this.checklistService = checklistService;
        this.pdfService = pdfService;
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

    private String form(Long id, PdfLayoutDTO layout, Model model) {
        model.addAttribute("checklist", checklistService.findById(id));
        model.addAttribute("pdfLayout", layout);
        model.addAttribute("groups", layoutService.findParts(id));
        return VIEW;
    }
}

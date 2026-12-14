package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.TemplateContentException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/builder")
public class BuilderController {

    private static final String VIEW_FORM = "builder/form";
    private static final String TYPE_TEMPLATE = "template";
    private static final String TYPE_LIST = "list";

    private static final int MAX_ELEMENTS = 2000;

    private final ChecklistTemplateService templateService;
    private final ChecklistService checklistService;

    public BuilderController(ChecklistTemplateService templateService, ChecklistService checklistService) {
        this.templateService = templateService;
        this.checklistService = checklistService;
    }

    @InitBinder("builder")
    public void configure(WebDataBinder binder) {
        binder.setAutoGrowCollectionLimit(MAX_ELEMENTS);
        binder.setDisallowedFields("templateCode", "baseVersionId");
    }

    @GetMapping
    public String show(@RequestParam(defaultValue = TYPE_TEMPLATE) String type, Model model) {
        boolean list = TYPE_LIST.equals(type);
        model.addAttribute("builder", list ? new ChecklistImportDTO() : new ChecklistTemplateCreateDTO());
        model.addAttribute("type", list ? TYPE_LIST : TYPE_TEMPLATE);
        return VIEW_FORM;
    }

    @PostMapping("/template")
    public String createTemplate(@Valid @ModelAttribute("builder") ChecklistTemplateCreateDTO createDTO,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        Map<String, String> contentErrors = Map.of();
        if (!result.hasErrors()) {
            try {
                ChecklistTemplateDTO created = templateService.create(createDTO);
                redirectAttributes.addFlashAttribute("success", "Plantilla creada correctamente");
                return "redirect:/templates/" + created.getId();
            } catch (DuplicateCodeException e) {
                result.rejectValue("code", "duplicate", e.getMessage());
            } catch (TemplateContentException e) {
                contentErrors = e.getErrors();
            }
        }
        return showErrors(TYPE_TEMPLATE, result, contentErrors, model);
    }

    @PostMapping("/list")
    public String createList(@Valid @ModelAttribute("builder") ChecklistImportDTO importDTO,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Map<String, String> contentErrors = Map.of();
        if (!result.hasErrors()) {
            try {
                ChecklistDTO created = checklistService.createFromImport(importDTO);
                redirectAttributes.addFlashAttribute("success", "Lista de chequeo creada correctamente");
                return "redirect:/checklists/" + created.getId();
            } catch (DuplicateCodeException e) {
                result.rejectValue("code", "duplicate", e.getMessage());
            } catch (TemplateContentException e) {
                contentErrors = e.getErrors();
            }
        }
        return showErrors(TYPE_LIST, result, contentErrors, model);
    }

    private String showErrors(String type, BindingResult result, Map<String, String> contentErrors, Model model) {
        Map<String, String> errors = new LinkedHashMap<>();
        result.getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        contentErrors.forEach(errors::putIfAbsent);
        model.addAttribute("errors", errors);
        model.addAttribute("type", type);
        return VIEW_FORM;
    }
}

package es.araujo.checktrans.controller;

import es.araujo.checktrans.domain.Appearance;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.ConcurrentChecklistChangeException;
import es.araujo.checktrans.exception.ConcurrentTemplateChangeException;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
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
        binder.setDisallowedFields("templateCode");
    }

    @ModelAttribute("colors")
    public List<Appearance.Option> colors() {
        return Appearance.COLORS;
    }

    @ModelAttribute("icons")
    public List<Appearance.Option> icons() {
        return Appearance.ICONS;
    }

    @GetMapping
    public String show(@RequestParam(defaultValue = TYPE_TEMPLATE) String type,
                       @RequestParam(required = false) Long templateId,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        if (!TYPE_LIST.equals(type)) {
            model.addAttribute("builder", new ChecklistTemplateCreateDTO());
            model.addAttribute("type", TYPE_TEMPLATE);
            return VIEW_FORM;
        }
        ChecklistImportDTO list = new ChecklistImportDTO();
        if (templateId != null) {
            if (!Boolean.TRUE.equals(templateService.findById(templateId).getActive())) {
                redirectAttributes.addFlashAttribute("error",
                        "La plantilla est\u00e1 desactivada y no admite listas nuevas");
                return "redirect:/builder?type=list";
            }
            ChecklistTemplateCreateDTO content = templateService.findContent(templateId);
            list.setName(content.getName());
            list.setColor(content.getColor());
            list.setIcon(content.getIcon());
            list.setHeaders(content.getHeaders());
            list.setPhases(content.getPhases());
            model.addAttribute("templateId", templateId);
            model.addAttribute("originVersionId", content.getBaseVersionId());
        }
        model.addAttribute("builder", list);
        model.addAttribute("type", TYPE_LIST);
        model.addAttribute("templates", templateService.findActive());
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
                             @RequestParam(required = false) Long originVersionId,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Map<String, String> contentErrors = Map.of();
        if (!result.hasErrors()) {
            try {
                ChecklistDTO created = originVersionId == null
                        ? checklistService.createFromImport(importDTO)
                        : checklistService.createFromTemplateContent(importDTO, originVersionId);
                redirectAttributes.addFlashAttribute("success", "Lista de chequeo creada correctamente");
                return "redirect:/checklists/" + created.getId();
            } catch (DuplicateCodeException e) {
                result.rejectValue("code", "duplicate", e.getMessage());
            } catch (TemplateContentException e) {
                contentErrors = e.getErrors();
            }
        }
        model.addAttribute("originVersionId", originVersionId);
        model.addAttribute("templates", templateService.findActive());
        return showErrors(TYPE_LIST, result, contentErrors, model);
    }

    @GetMapping("/template/{id}")
    public String editTemplate(@PathVariable Long id, Model model) {
        model.addAttribute("builder", templateService.findContent(id));
        model.addAttribute("type", TYPE_TEMPLATE);
        model.addAttribute("editId", id);
        return VIEW_FORM;
    }

    @GetMapping("/list/{id}")
    public String editList(@PathVariable Long id, Model model) {
        model.addAttribute("builder", checklistService.findContent(id));
        model.addAttribute("type", TYPE_LIST);
        model.addAttribute("editId", id);
        return VIEW_FORM;
    }

    @PostMapping("/template/{id}")
    public String updateTemplate(@PathVariable Long id,
                                 @Valid @ModelAttribute("builder") ChecklistTemplateCreateDTO updateDTO,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        Map<String, String> contentErrors = Map.of();
        if (!result.hasErrors()) {
            try {
                redirectAttributes.addFlashAttribute("success", templateService.update(id, updateDTO)
                        ? "Plantilla actualizada correctamente"
                        : "No hab\u00eda cambios que guardar");
                return "redirect:/templates/" + id;
            } catch (DuplicateCodeException e) {
                result.rejectValue("code", "duplicate", e.getMessage());
            } catch (TemplateContentException e) {
                contentErrors = e.getErrors();
            } catch (ConcurrentTemplateChangeException e) {
                model.addAttribute("formError", e.getMessage());
            }
        }
        model.addAttribute("editId", id);
        return showErrors(TYPE_TEMPLATE, result, contentErrors, model);
    }

    @PostMapping("/list/{id}")
    public String updateList(@PathVariable Long id,
                             @Valid @ModelAttribute("builder") ChecklistEditDTO editDTO,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Map<String, String> contentErrors = Map.of();
        if (!result.hasErrors()) {
            try {
                redirectAttributes.addFlashAttribute("success", checklistService.update(id, editDTO)
                        ? "Lista actualizada correctamente"
                        : "No hab\u00eda cambios que guardar");
                return "redirect:/checklists/" + id;
            } catch (DuplicateCodeException e) {
                result.rejectValue("code", "duplicate", e.getMessage());
            } catch (TemplateContentException e) {
                contentErrors = e.getErrors();
            } catch (ConcurrentChecklistChangeException e) {
                model.addAttribute("formError", e.getMessage());
            }
        }
        model.addAttribute("editId", id);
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

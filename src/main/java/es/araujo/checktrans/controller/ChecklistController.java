package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.exception.ConcurrentChecklistChangeException;
import es.araujo.checktrans.exception.TemplateContentException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.ChecklistInUseException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import es.araujo.checktrans.service.PdfLayoutChangeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/checklists")
public class ChecklistController {

    private static final String REDIRECT_CHECKLISTS = "redirect:/checklists";
    private static final String VIEW_LIST = "checklist/list";
    private static final String VIEW_FORM = "checklist/form";
    private static final String VIEW_DETAIL = "checklist/detail";
    private static final String VIEW_EDIT = "checklist/edit";

    private static final int MAX_ELEMENTS = 2000;

    private final ChecklistService checklistService;
    private final ChecklistTemplateService templateService;

    private final ChecklistExecutionService executionService;

    private final PdfLayoutChangeService layoutChangeService;

    public ChecklistController(ChecklistService checklistService,
                                ChecklistTemplateService templateService,
                                ChecklistExecutionService executionService,
                                PdfLayoutChangeService layoutChangeService) {
        this.checklistService = checklistService;
        this.templateService = templateService;
        this.executionService = executionService;
        this.layoutChangeService = layoutChangeService;
    }

    @InitBinder("checklist")
    public void allowLongLists(WebDataBinder binder) {
        binder.setAutoGrowCollectionLimit(MAX_ELEMENTS);
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(required = false) String search,
                       Model model) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ChecklistDTO> checklistPage;

        if (search != null && !search.isBlank()) {
            checklistPage = checklistService.search(search, pageable);
            model.addAttribute("search", search);
        } else {
            checklistPage = checklistService.findAll(pageable);
        }

        model.addAttribute("checklists", checklistPage);
        model.addAttribute("lastExecutions", executionService.findLatestByChecklist(
                checklistPage.map(ChecklistDTO::getId).getContent()));
        model.addAttribute("runningExecutions", executionService.findInProgressByChecklist(
                checklistPage.map(ChecklistDTO::getId).getContent()));
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", checklistPage.getTotalPages());
        model.addAttribute("totalItems", checklistPage.getTotalElements());
        return VIEW_LIST;
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("checklist", new ChecklistCreateDTO());
        model.addAttribute("templates", templateService.findActive());
        return VIEW_FORM;
    }

    @GetMapping("/from-template/{templateId}")
    public String showCreateFromTemplate(@PathVariable Long templateId,
                                         Model model,
                                         RedirectAttributes redirectAttributes) {
        ChecklistTemplateDTO template = templateService.findById(templateId);
        if (!Boolean.TRUE.equals(template.getActive())) {
            redirectAttributes.addFlashAttribute("error",
                    "La plantilla est\u00e1 desactivada y no admite listas nuevas");
            return "redirect:/templates/" + templateId;
        }
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setTemplateId(templateId);
        createDTO.setName(template.getName());
        model.addAttribute("checklist", createDTO);
        model.addAttribute("templates", templateService.findActive());
        model.addAttribute("selectedTemplate", template);
        return VIEW_FORM;
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("checklist") ChecklistCreateDTO createDTO,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (createDTO.getTemplateId() == null && (createDTO.getName() == null || createDTO.getName().isBlank())) {
            result.rejectValue("name", "checklist.name.required", "El nombre es obligatorio");
        }
        if (result.hasErrors()) {
            model.addAttribute("templates", templateService.findActive());
            addSelectedTemplate(model, createDTO.getTemplateId());
            return VIEW_FORM;
        }

        try {
            ChecklistDTO created = checklistService.create(createDTO);
            redirectAttributes.addFlashAttribute("success", "Lista de chequeo creada correctamente");
            String target = REDIRECT_CHECKLISTS + "/" + created.getId();
            return createDTO.getTemplateId() == null ? target + "/edit" : target;
        } catch (DuplicateCodeException e) {
            model.addAttribute("templates", templateService.findActive());
            addSelectedTemplate(model, createDTO.getTemplateId());
            result.rejectValue("code", "duplicate", e.getMessage());
            return VIEW_FORM;
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ChecklistDTO checklist = checklistService.findById(id);
        model.addAttribute("checklist", checklist);
        model.addAttribute("executions", executionService.findByChecklist(id));
        model.addAttribute("layoutChanges", layoutChangeService.find(id).orElse(null));

        return VIEW_DETAIL;
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("checklist", checklistService.findContent(id));
        model.addAttribute("checklistId", id);
        return VIEW_EDIT;
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("checklist") ChecklistEditDTO editDTO,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        Map<String, String> contentErrors = Map.of();
        if (!result.hasErrors()) {
            try {
                String message = checklistService.update(id, editDTO)
                        ? "Lista actualizada correctamente"
                        : "No hab\u00eda cambios que guardar";
                redirectAttributes.addFlashAttribute("success", message);
                return REDIRECT_CHECKLISTS + "/" + id;
            } catch (DuplicateCodeException e) {
                result.rejectValue("code", "duplicate", e.getMessage());
            } catch (TemplateContentException e) {
                contentErrors = e.getErrors();
            } catch (ConcurrentChecklistChangeException e) {
                model.addAttribute("formError", e.getMessage());
            }
        }
        Map<String, String> errors = new LinkedHashMap<>();
        result.getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        contentErrors.forEach(errors::putIfAbsent);
        model.addAttribute("errors", errors);
        model.addAttribute("checklistId", id);
        return VIEW_EDIT;
    }

    @GetMapping("/{id}/versions")
    public String versions(@PathVariable Long id, Model model) {
        model.addAttribute("checklist", checklistService.findById(id));
        model.addAttribute("versions", checklistService.findVersions(id));
        return "checklist/versions";
    }

    @GetMapping("/{id}/versions/{versionNumber}")
    public String versionDetail(@PathVariable Long id, @PathVariable Integer versionNumber, Model model) {
        model.addAttribute("checklist", checklistService.findById(id));
        model.addAttribute("versionNumber", versionNumber);
        model.addAttribute("content", checklistService.findVersionContent(id, versionNumber));
        return "checklist/version-detail";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            checklistService.delete(id);
        } catch (ChecklistInUseException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return REDIRECT_CHECKLISTS + "/" + id;
        }
        redirectAttributes.addFlashAttribute("success", "Lista de chequeo eliminada correctamente");
        return REDIRECT_CHECKLISTS;
    }

    private void addSelectedTemplate(Model model, Long templateId) {
        if (templateId != null) {
            try {
                model.addAttribute("selectedTemplate", templateService.findById(templateId));
            } catch (ResourceNotFoundException e) {
                // plantilla eliminada entre medias, ignorar
            }
        }
    }
}

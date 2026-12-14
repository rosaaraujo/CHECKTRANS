package es.araujo.checktrans.controller;

import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.PasswordChangeDTO;
import es.araujo.checktrans.dto.UserCreateDTO;
import es.araujo.checktrans.dto.UserDTO;
import es.araujo.checktrans.dto.UserEditDTO;
import es.araujo.checktrans.exception.UserRuleException;
import es.araujo.checktrans.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
public class UserController {

    private static final String REDIRECT_USERS = "redirect:/users";
    private static final String VIEW_LIST = "user/list";
    private static final String VIEW_FORM = "user/form";
    private static final String VIEW_EDIT = "user/edit";

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @ModelAttribute("roles")
    public UserRole[] roles() {
        return UserRole.values();
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.findAll());
        return VIEW_LIST;
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("user", new UserCreateDTO());
        return VIEW_FORM;
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("user") UserCreateDTO dto,
                         BindingResult result,
                         RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                userService.create(dto);
                redirectAttributes.addFlashAttribute("success", "Usuario creado correctamente");
                return REDIRECT_USERS;
            } catch (UserRuleException e) {
                result.rejectValue(e.getField(), "rule", e.getMessage());
            }
        }
        return VIEW_FORM;
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        UserDTO account = userService.findById(id);
        UserEditDTO dto = new UserEditDTO();
        dto.setFullName(account.fullName());
        dto.setEmail(account.email());
        dto.setRole(account.role());
        dto.setActive(account.active());
        model.addAttribute("account", account);
        model.addAttribute("user", dto);
        model.addAttribute("passwordChange", new PasswordChangeDTO());
        return VIEW_EDIT;
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("user") UserEditDTO dto,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                userService.update(id, dto);
                redirectAttributes.addFlashAttribute("success", "Usuario guardado correctamente");
                return REDIRECT_USERS;
            } catch (UserRuleException e) {
                result.rejectValue(e.getField(), "rule", e.getMessage());
            }
        }
        model.addAttribute("account", userService.findById(id));
        model.addAttribute("passwordChange", new PasswordChangeDTO());
        return VIEW_EDIT;
    }

    @PostMapping("/{id}/password")
    public String changePassword(@PathVariable Long id,
                                 @Valid @ModelAttribute("passwordChange") PasswordChangeDTO dto,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                userService.changePassword(id, dto.getPassword());
                redirectAttributes.addFlashAttribute("success", "Contrase\u00f1a cambiada");
                return REDIRECT_USERS;
            } catch (UserRuleException e) {
                result.rejectValue(e.getField(), "rule", e.getMessage());
            }
        }
        UserDTO account = userService.findById(id);
        UserEditDTO edit = new UserEditDTO();
        edit.setFullName(account.fullName());
        edit.setEmail(account.email());
        edit.setRole(account.role());
        edit.setActive(account.active());
        model.addAttribute("account", account);
        model.addAttribute("user", edit);
        return VIEW_EDIT;
    }
}

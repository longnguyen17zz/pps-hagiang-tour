package vn.hagiang.cms.controller;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRole;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.dto.CmsUserView;
import vn.hagiang.cms.dto.NewUserForm;
import vn.hagiang.cms.dto.UserAccessForm;
import vn.hagiang.cms.service.CmsUserService;

@Controller
@RequestMapping("/cms/users")
class CmsUserController {

	private final CmsUserService users;

	CmsUserController(CmsUserService users) {
		this.users = users;
	}

	@ModelAttribute("allRoles")
	CmsRole[] allRoles() {
		return CmsRole.values();
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("users", users.findAll().stream().map(CmsUserView::of).toList());
		return "cms/users";
	}

	@GetMapping("/new")
	String newForm(Model model) {
		model.addAttribute("form", new NewUserForm("", Set.of()));
		return "cms/user-new";
	}

	@PostMapping
	String create(@AuthenticationPrincipal CmsPrincipal me, @Valid @ModelAttribute("form") NewUserForm form, BindingResult result,
			RedirectAttributes flash) {
		if (result.getTarget() == null) { // a role the form does not offer
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		if (result.hasErrors()) {
			return "cms/user-new";
		}
		try {
			UUID id = users.create(me, form.email(), form.roles());
			flash.addFlashAttribute("link", linkUrl(users.issuePasswordLink(me, id)));
			return "redirect:/cms/users/" + id;
		}
		catch (CmsRuleException ex) {
			result.rejectValue("email", "rule", ex.getMessage());
			return "cms/user-new";
		}
	}

	@GetMapping("/{id}")
	String detail(@PathVariable UUID id, Model model) {
		model.addAttribute("user", users.find(id).map(CmsUserView::of)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
		return "cms/user";
	}

	@PostMapping("/{id}")
	String update(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @Valid UserAccessForm form,
			BindingResult result, RedirectAttributes flash) {
		if (result.hasErrors()) {
			flash.addFlashAttribute("error", "Chọn ít nhất một vai trò.");
		}
		else {
			try {
				users.updateAccess(me, id, form.roles(), form.active());
				flash.addFlashAttribute("notice", "Đã lưu.");
			}
			catch (CmsRuleException ex) {
				flash.addFlashAttribute("error", ex.getMessage());
			}
		}
		return "redirect:/cms/users/" + id;
	}

	@PostMapping("/{id}/password-link")
	String passwordLink(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, RedirectAttributes flash) {
		try {
			flash.addFlashAttribute("link", linkUrl(users.issuePasswordLink(me, id)));
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
		}
		return "redirect:/cms/users/" + id;
	}

	private static String linkUrl(String token) {
		return ServletUriComponentsBuilder.fromCurrentContextPath().path("/cms/set-password").queryParam("token", token)
			.toUriString();
	}

}

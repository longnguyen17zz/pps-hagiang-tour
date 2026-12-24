package vn.hagiang.content.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.hagiang.cms.controller.CleanText;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.content.domain.Codes.SourceType;
import vn.hagiang.content.dto.Option;
import vn.hagiang.content.dto.SourceForm;
import vn.hagiang.content.dto.SourceRow;
import vn.hagiang.content.service.SourceService;

@Controller
@RequestMapping("/cms/sources")
class CmsSourceController {

	private static final int LAST_PAGE = 1000;

	private static final SourceForm EMPTY = new SourceForm(null, null, null, null, null, null);

	private final SourceService sources;

	CmsSourceController(SourceService sources) {
		this.sources = sources;
	}

	@InitBinder
	void initBinder(WebDataBinder binder) {
		CleanText.register(binder);
	}

	@GetMapping
	String list(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, Model model) {
		int safePage = Math.clamp(page, 0, LAST_PAGE);
		List<SourceRow> found = sources.search(q, safePage);
		model.addAttribute("q", q);
		model.addAttribute("rows", found.stream().limit(SourceService.PAGE_SIZE).toList());
		model.addAttribute("page", safePage);
		model.addAttribute("hasNext", found.size() > SourceService.PAGE_SIZE && safePage < LAST_PAGE);
		return "cms/sources";
	}

	@GetMapping("/new")
	String newForm(Model model) {
		return form(null, EMPTY, List.of(), model);
	}

	@PostMapping
	String create(@AuthenticationPrincipal CmsPrincipal me, @Valid @ModelAttribute("form") SourceForm form, BindingResult result,
			Model model, RedirectAttributes flash) {
		if (result.hasErrors()) {
			return form(null, form, messages(result), model);
		}
		try {
			UUID id = sources.create(me, form);
			flash.addFlashAttribute("notice", "Đã thêm nguồn.");
			return "redirect:/cms/sources/" + id;
		}
		catch (CmsRuleException ex) {
			return form(null, form, List.of(ex.getMessage()), model);
		}
	}

	@GetMapping("/{id}")
	String edit(@PathVariable UUID id, Model model) {
		return form(id, sources.get(id), List.of(), model);
	}

	@PostMapping("/{id}")
	String save(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @Valid @ModelAttribute("form") SourceForm form,
			BindingResult result, Model model, RedirectAttributes flash) {
		if (result.hasErrors()) {
			return form(id, form, messages(result), model);
		}
		try {
			sources.update(me, id, form);
			flash.addFlashAttribute("notice", "Đã lưu.");
			return "redirect:/cms/sources/" + id;
		}
		catch (CmsRuleException ex) {
			return form(id, form, List.of(ex.getMessage()), model);
		}
	}

	@PostMapping("/{id}/remove")
	String remove(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, RedirectAttributes flash) {
		try {
			sources.delete(me, id);
			flash.addFlashAttribute("notice", "Đã xóa nguồn.");
			return "redirect:/cms/sources";
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
			return "redirect:/cms/sources/" + id;
		}
	}

	private String form(UUID id, SourceForm form, List<String> problems, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("s", form == null ? EMPTY : form);
		model.addAttribute("problems", problems);
		model.addAttribute("types", Option.of(SourceType.values()));
		model.addAttribute("usages", id == null ? List.of() : sources.usages(id));
		return "cms/source";
	}

	private static List<String> messages(BindingResult result) {
		return result.getFieldErrors().stream()
			.map((FieldError e) -> e.isBindingFailure() ? "Giá trị \"" + e.getRejectedValue() + "\" không hợp lệ." : e.getDefaultMessage())
			.distinct().toList();
	}

}

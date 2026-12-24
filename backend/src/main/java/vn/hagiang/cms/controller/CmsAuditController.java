package vn.hagiang.cms.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import vn.hagiang.cms.dto.AuditEntry;
import vn.hagiang.cms.dto.AuditFilter;
import vn.hagiang.cms.service.AuditService;

@Controller
class CmsAuditController {

	private static final int LAST_PAGE = 1000;

	private final AuditService audit;

	CmsAuditController(AuditService audit) {
		this.audit = audit;
	}

	/** A malformed date is ignored and shows as an empty field, like any other cleared filter. */
	@GetMapping("/cms/audit")
	String list(@ModelAttribute("filter") AuditFilter filter, BindingResult result, @RequestParam(defaultValue = "0") int page,
			Model model) {
		AuditFilter usable = result.hasErrors() ? new AuditFilter(null, null, null, null) : filter;
		int safePage = Math.clamp(page, 0, LAST_PAGE);
		List<AuditEntry> found = audit.find(usable, safePage);
		model.addAttribute("f", usable);
		model.addAttribute("entries", found.stream().limit(AuditService.PAGE_SIZE).toList());
		model.addAttribute("actions", audit.actions());
		model.addAttribute("page", safePage);
		model.addAttribute("hasNext", found.size() > AuditService.PAGE_SIZE && safePage < LAST_PAGE);
		return "cms/audit";
	}

}

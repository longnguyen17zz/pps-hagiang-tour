package vn.hagiang.cms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.service.CmsUserService;

@Controller
@RequestMapping("/cms/set-password")
class CmsPasswordController {

	private final CmsUserService users;

	CmsPasswordController(CmsUserService users) {
		this.users = users;
	}

	@GetMapping
	String form(@RequestParam(defaultValue = "") String token, Model model) {
		return page(token, null, model);
	}

	@PostMapping
	String submit(@RequestParam String token, @RequestParam String password, @RequestParam String repeat, Model model) {
		if (!password.equals(repeat)) {
			return page(token, "Hai lần nhập mật khẩu không giống nhau.", model);
		}
		try {
			users.setPassword(token, password);
		}
		catch (CmsRuleException ex) {
			return page(token, ex.getMessage(), model);
		}
		return "redirect:/cms/login?password";
	}

	private String page(String token, String error, Model model) {
		model.addAttribute("token", token);
		model.addAttribute("usable", users.isUsableLink(token));
		model.addAttribute("error", error);
		return "cms/set-password";
	}

}

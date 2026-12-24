package vn.hagiang.cms.controller;

import java.util.Map;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
class CmsHomeController {

	@GetMapping("/cms")
	String home() {
		return "cms/home";
	}

	@GetMapping("/cms/login")
	String login() {
		return "cms/login";
	}

	/**
	 * UC-20 A4: the edit form asks this before it submits. An expired session answers
	 * with a redirect, so the page can keep what was typed; after signing in again in
	 * another tab, the token here is the one that works.
	 */
	@GetMapping("/cms/session")
	@ResponseBody
	Map<String, String> session(CsrfToken csrf) {
		return Map.of("csrf", csrf.getToken());
	}

	/** Any method: a refused POST is forwarded here as a POST. */
	@RequestMapping("/cms/denied")
	String denied() {
		return "cms/denied";
	}

}

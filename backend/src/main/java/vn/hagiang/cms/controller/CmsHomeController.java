package vn.hagiang.cms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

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

	/** Any method: a refused POST is forwarded here as a POST. */
	@RequestMapping("/cms/denied")
	String denied() {
		return "cms/denied";
	}

}

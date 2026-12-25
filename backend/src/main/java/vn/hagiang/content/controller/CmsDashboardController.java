package vn.hagiang.content.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.content.service.ContentService;
import vn.hagiang.media.service.MediaService;

/** UC-27: the CMS home page with its reminders. */
@Controller
class CmsDashboardController {

	private final ContentService contents;

	private final MediaService media;

	CmsDashboardController(ContentService contents, MediaService media) {
		this.contents = contents;
		this.media = media;
	}

	@GetMapping("/cms")
	String home(@AuthenticationPrincipal CmsPrincipal me, Model model) {
		if (me.has("EDITOR") || me.has("PUBLISHER")) {
			model.addAttribute("photos", media.needingAttention());
			model.addAttribute("overdue", contents.overdue());
			model.addAttribute("today", MediaService.today());
			model.addAttribute("reminderDays", media.reminderDays());
		}
		return "cms/home";
	}

}

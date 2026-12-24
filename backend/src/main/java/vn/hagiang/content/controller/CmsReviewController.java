package vn.hagiang.content.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.hagiang.cms.controller.CleanText;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.dto.BatchResult;
import vn.hagiang.content.dto.ContentItem;
import vn.hagiang.content.dto.Pick;
import vn.hagiang.content.dto.ReviewRow;
import vn.hagiang.content.service.ContentService;
import vn.hagiang.content.service.ReviewService;

/** Everything here needs PUBLISHER, see CmsSecurityConfig. */
@Controller
@RequestMapping("/cms/reviews")
class CmsReviewController {

	private static final int LAST_PAGE = 1000;

	private final ReviewService reviews;

	private final ContentService contents;

	CmsReviewController(ReviewService reviews, ContentService contents) {
		this.reviews = reviews;
		this.contents = contents;
	}

	@InitBinder
	void initBinder(WebDataBinder binder) {
		CleanText.register(binder);
	}

	@GetMapping
	String queue(@RequestParam(defaultValue = "0") int page, Model model) {
		int safePage = Math.clamp(page, 0, LAST_PAGE);
		List<ReviewRow> found = reviews.queue(safePage);
		model.addAttribute("rows", found.stream().limit(ReviewService.PAGE_SIZE).toList());
		model.addAttribute("page", safePage);
		model.addAttribute("hasNext", found.size() > ReviewService.PAGE_SIZE && safePage < LAST_PAGE);
		return "cms/reviews";
	}

	@PostMapping("/publish")
	String publishAll(@AuthenticationPrincipal CmsPrincipal me, @RequestParam(required = false) List<Pick> pick,
			RedirectAttributes flash) {
		if (pick == null) {
			flash.addFlashAttribute("error", "Chọn ít nhất một bài.");
			return "redirect:/cms/reviews";
		}
		BatchResult result = reviews.publishAll(me, pick);
		flash.addFlashAttribute("notice", "Đã publish " + result.published() + " bài.");
		flash.addFlashAttribute("refused", result.refused());
		return "redirect:/cms/reviews";
	}

	@GetMapping("/{id}")
	String review(@PathVariable UUID id, Model model) {
		ContentItem item = contents.get(id);
		ContentDraft draft = contents.latestDraft(item);
		model.addAttribute("item", item);
		model.addAttribute("draft", draft);
		model.addAttribute("missing", contents.missingForPublish(draft));
		model.addAttribute("changes", reviews.changes(item));
		return "cms/review";
	}

	@PostMapping("/{id}/publish")
	String publish(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			RedirectAttributes flash) {
		return act("/cms/reviews", "/cms/reviews/" + id, "Đã publish.", flash, () -> reviews.publish(me, id, version));
	}

	@PostMapping("/{id}/reject")
	String reject(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			@RequestParam(required = false) String reason, RedirectAttributes flash) {
		return act("/cms/reviews", "/cms/reviews/" + id, "Đã trả bài cho người soạn.", flash,
				() -> reviews.reject(me, id, version, reason));
	}

	@GetMapping("/{id}/unpublish")
	String unpublishForm(@PathVariable UUID id, Model model) {
		ContentItem item = contents.get(id);
		model.addAttribute("item", item);
		model.addAttribute("name", contents.latestDraft(item).title());
		model.addAttribute("usages", contents.usages(id));
		return "cms/unpublish";
	}

	@PostMapping("/{id}/unpublish")
	String unpublish(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam(required = false) String reason,
			RedirectAttributes flash) {
		return act("/cms/content/" + id, "/cms/reviews/" + id + "/unpublish", "Đã gỡ khỏi trang công khai.", flash,
				() -> reviews.unpublish(me, id, reason));
	}

	@PostMapping("/{id}/restore")
	String restore(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version, @RequestParam int from,
			RedirectAttributes flash) {
		return act("/cms/content/" + id, "/cms/content/" + id + "/versions", "Đã khôi phục thành bản nháp mới. Cần gửi duyệt để publish.",
				flash, () -> flash.addFlashAttribute("warnings", reviews.restore(me, id, version, from)));
	}

	private static String act(String next, String back, String done, RedirectAttributes flash, Runnable action) {
		try {
			action.run();
			flash.addFlashAttribute("notice", done);
			return "redirect:" + next;
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
			return "redirect:" + back;
		}
	}

}

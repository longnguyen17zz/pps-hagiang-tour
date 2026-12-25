package vn.hagiang.content.controller;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.hagiang.cms.controller.CleanText;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.content.domain.Codes;
import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.domain.DraftRejectedException;
import vn.hagiang.content.dto.ContentFilter;
import vn.hagiang.content.dto.ContentItem;
import vn.hagiang.content.dto.ContentRow;
import vn.hagiang.content.dto.Option;
import vn.hagiang.content.service.ContentService;
import vn.hagiang.content.service.SourceService;
import vn.hagiang.region.service.RegionService;

@Controller
@RequestMapping("/cms/content")
class CmsContentController {

	private static final int LAST_PAGE = 1000;

	private final ContentService contents;

	private final SourceService sources;

	private final RegionService regions;

	private final PreviewModel preview;

	CmsContentController(ContentService contents, SourceService sources, RegionService regions, PreviewModel preview) {
		this.contents = contents;
		this.sources = sources;
		this.regions = regions;
		this.preview = preview;
	}

	@InitBinder
	void initBinder(WebDataBinder binder) {
		if ("draft".equals(binder.getObjectName())) {
			binder.initDirectFieldAccess();
			binder.setDisallowedFields("itinerary.path");
		}
		CleanText.register(binder);
	}

	@GetMapping
	String list(@AuthenticationPrincipal CmsPrincipal me, @ModelAttribute("filter") ContentFilter filter, BindingResult result,
			@RequestParam(defaultValue = "0") int page, Model model) {
		ContentFilter usable = result.hasErrors() ? new ContentFilter(null, null, null, null, false, false) : filter;
		int safePage = Math.clamp(page, 0, LAST_PAGE);
		List<ContentRow> found = contents.search(usable, me, safePage);
		model.addAttribute("f", usable);
		model.addAttribute("rows", found.stream().limit(ContentService.PAGE_SIZE).toList());
		model.addAttribute("page", safePage);
		model.addAttribute("hasNext", found.size() > ContentService.PAGE_SIZE && safePage < LAST_PAGE);
		model.addAttribute("kinds", Option.of(Kind.values()));
		model.addAttribute("statuses", Option.of(Codes.Status.values()));
		model.addAttribute("regions", regionOptions());
		return "cms/content-list";
	}

	@GetMapping("/new")
	String newForm(@RequestParam Kind kind, Model model) {
		return form(null, kind, 0, new ContentDraft(), List.of(), model);
	}

	@PostMapping
	String create(@AuthenticationPrincipal CmsPrincipal me, @RequestParam Kind kind, @ModelAttribute("draft") ContentDraft draft,
			BindingResult result, Model model, RedirectAttributes flash) {
		if (result.hasErrors()) {
			return form(null, kind, 0, draft, unreadable(result), model);
		}
		try {
			UUID id = contents.create(me, kind, draft);
			return saved(id, draft, flash);
		}
		catch (DraftRejectedException ex) {
			return form(null, kind, 0, draft, ex.problems(), model);
		}
	}

	@GetMapping("/{id}")
	String edit(@PathVariable UUID id, Model model) {
		ContentItem item = contents.get(id);
		return form(item, item.kind(), item.version(), contents.latestDraft(item), List.of(), model);
	}

	@PostMapping("/{id}")
	String save(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			@ModelAttribute("draft") ContentDraft draft, BindingResult result, Model model, RedirectAttributes flash) {
		ContentItem item = contents.get(id);
		if (result.hasErrors()) {
			return form(item, item.kind(), version, draft, unreadable(result), model);
		}
		try {
			contents.save(me, id, version, draft);
			return saved(id, draft, flash);
		}
		catch (DraftRejectedException ex) {
			return form(item, item.kind(), version, draft, ex.problems(), model);
		}
	}

	@PostMapping("/{id}/route")
	String uploadRoute(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			@RequestParam MultipartFile file, RedirectAttributes flash) throws IOException {
		byte[] bytes = file.getBytes();
		return act(id, flash, "Đã lưu tuyến đường.", () -> contents.saveRoute(me, id, version, bytes));
	}

	@PostMapping("/{id}/route/remove")
	String removeRoute(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			RedirectAttributes flash) {
		return act(id, flash, "Đã bỏ tuyến đường.", () -> contents.saveRoute(me, id, version, null));
	}

	@GetMapping("/{id}/submit")
	String submitForm(@PathVariable UUID id, Model model) {
		ContentItem item = contents.get(id);
		ContentDraft draft = contents.latestDraft(item);
		model.addAttribute("item", item);
		model.addAttribute("name", draft.title());
		model.addAttribute("missing", contents.missingForPublish(draft));
		return "cms/content-submit";
	}

	@PostMapping("/{id}/submit")
	String submit(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			RedirectAttributes flash) {
		return act(id, flash, "Đã gửi duyệt.", () -> contents.submit(me, id, version));
	}

	@PostMapping("/{id}/withdraw")
	String withdraw(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, RedirectAttributes flash) {
		return act(id, flash, "Đã rút lại, bài sửa được tiếp.", () -> contents.withdraw(me, id));
	}

	@PostMapping("/{id}/remove")
	String remove(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, RedirectAttributes flash) {
		try {
			flash.addFlashAttribute("notice", contents.remove(me, id) ? "Đã xóa bản nháp." : "Đã chuyển vào lưu trữ.");
			return "redirect:/cms/content";
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
			return "redirect:/cms/content/" + id;
		}
	}

	@GetMapping("/{id}/preview")
	String preview(@PathVariable UUID id, @RequestParam(defaultValue = "vi") String locale,
			@RequestParam(required = false) Integer version, Model model) {
		ContentItem item = contents.get(id);
		preview.fill(model, item, version == null ? contents.latestDraft(item) : contents.draftOf(item, version),
				"en".equals(locale) ? "en" : "vi");
		return "cms/content-preview";
	}

	@GetMapping("/{id}/versions")
	String versions(@PathVariable UUID id, Model model) {
		ContentItem item = contents.get(id);
		model.addAttribute("item", item);
		model.addAttribute("name", contents.latestDraft(item).title());
		model.addAttribute("versions", contents.versions(item));
		return "cms/content-versions";
	}

	private String act(UUID id, RedirectAttributes flash, String done, Runnable action) {
		try {
			action.run();
			flash.addFlashAttribute("notice", done);
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
		}
		return "redirect:/cms/content/" + id;
	}

	private String saved(UUID id, ContentDraft draft, RedirectAttributes flash) {
		flash.addFlashAttribute("notice", "Đã lưu bản nháp.");
		flash.addFlashAttribute("warnings", contents.warnings(draft));
		return "redirect:/cms/content/" + id;
	}

	private static List<String> unreadable(BindingResult result) {
		return result.getFieldErrors().stream()
			.map(e -> "Giá trị \"" + e.getRejectedValue() + "\" không hợp lệ (" + e.getField() + ").").distinct().toList();
	}

	private String form(ContentItem item, Kind kind, int version, ContentDraft draft, List<String> problems, Model model) {
		model.addAttribute("item", item);
		model.addAttribute("kind", kind);
		model.addAttribute("version", version);
		draft.normalize(kind);
		if (item != null && kind == Kind.ITINERARY) {
			// Not part of the form, so a refused post does not carry it.
			draft.itinerary.path = contents.latestDraft(item).itinerary.path;
		}
		model.addAttribute("draft", draft);
		model.addAttribute("problems", problems);
		model.addAttribute("editable", item == null || item.editable());
		model.addAttribute("unpublishedEdits", item != null && contents.hasUnpublishedEdits(item));
		model.addAttribute("rejection", item == null ? null : contents.rejection(item).orElse(null));
		model.addAttribute("blank", new BlankRows());
		model.addAttribute("sectionKeys", Option.of(Codes.SectionKey.values()));
		model.addAttribute("sourceOptions", sources.all().stream().map(s -> new Option(s.id().toString(), s.title())).toList());
		model.addAttribute("regions", regionOptions());
		switch (kind) {
			case PLACE, SERVICE -> {
				model.addAttribute("localities", regions.localities().stream()
					.map(l -> new Option(l.id().toString(), l.regionName() + ": " + l.nameVi())).toList());
				model.addAttribute("placeCategories", Option.of(Codes.PlaceCategory.values()));
				model.addAttribute("serviceCategories", Option.of(Codes.ServiceCategory.values()));
				model.addAttribute("subtypes", Option.of(Codes.Subtype.values()));
				model.addAttribute("priceUnits", Option.of(Codes.PriceUnit.values()));
				model.addAttribute("operatingStatuses", Option.of(Codes.OperatingStatus.values()));
				model.addAttribute("yesNo", List.of(new Option("true", "Có"), new Option("false", "Không")));
			}
			case ITINERARY -> {
				model.addAttribute("places", contents.placeOptions());
				model.addAttribute("meals", Option.of(Codes.Meal.values()));
			}
			case GUIDE -> {
				model.addAttribute("topics", Option.of(Codes.Topic.values()));
				model.addAttribute("crowdLevels", Option.of(Codes.CrowdLevel.values()));
			}
			case REGION -> {
			}
		}
		return "cms/content-form";
	}

	private List<Option> regionOptions() {
		return regions.regions().stream().map(r -> new Option(r.id().toString(), r.nameVi())).toList();
	}

	/** Empty rows the page copies when the editor adds one. */
	static class BlankRows {

		public final ContentDraft.Section section = new ContentDraft.Section();

		public final ContentDraft.Photo photo = new ContentDraft.Photo();

		public final ContentDraft.Faq faq = new ContentDraft.Faq();

		public final ContentDraft.Day day = new ContentDraft.Day();

		public final ContentDraft.Stop stop = new ContentDraft.Stop();

		public final ContentDraft.Route route = new ContentDraft.Route();

	}

}

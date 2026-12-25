package vn.hagiang.media.controller;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import vn.hagiang.content.dto.Option;
import vn.hagiang.media.domain.DuplicatePhotoException;
import vn.hagiang.media.dto.MediaFilter;
import vn.hagiang.media.dto.MediaForm;
import vn.hagiang.media.dto.MediaRow;
import vn.hagiang.media.service.MediaService;

@Controller
@RequestMapping("/cms/media")
class CmsMediaController {

	private static final int LAST_PAGE = 1000;

	private static final MediaForm EMPTY = new MediaForm(null, null, null, null, null, null);

	private final MediaService media;

	CmsMediaController(MediaService media) {
		this.media = media;
	}

	@InitBinder
	void initBinder(WebDataBinder binder) {
		CleanText.register(binder);
	}

	@GetMapping
	String list(@ModelAttribute("filter") MediaFilter filter, BindingResult result, @RequestParam(defaultValue = "0") int page,
			Model model) {
		fill(result.hasErrors() ? new MediaFilter(null, null) : filter, page, model);
		model.addAttribute("needs", List.of(new Option("EXPIRING", "Hết quyền hoặc sắp hết"), new Option("CONSENT", "Chưa có đồng ý")));
		return "cms/media-list";
	}

	/** Part of a page: the photo picker of the content form loads it. */
	@GetMapping("/picker")
	String picker(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, Model model) {
		fill(new MediaFilter(q, null), page, model);
		return "cms/media-list :: picker";
	}

	@GetMapping("/new")
	String newForm(Model model) {
		return form(null, 0, EMPTY, List.of(), model);
	}

	@PostMapping
	String upload(@AuthenticationPrincipal CmsPrincipal me, @Valid @ModelAttribute("form") MediaForm form, BindingResult result,
			@RequestParam MultipartFile file, Model model, RedirectAttributes flash) throws IOException {
		if (result.hasErrors()) {
			return form(null, 0, form, messages(result), model);
		}
		try {
			UUID id = media.upload(me, file, form);
			flash.addFlashAttribute("notice", "Đã tải ảnh lên.");
			return "redirect:/cms/media/" + id;
		}
		catch (DuplicatePhotoException ex) {
			model.addAttribute("existing", ex.existing());
			return form(null, 0, form, List.of(ex.getMessage()), model);
		}
		catch (CmsRuleException ex) {
			return form(null, 0, form, List.of(ex.getMessage()), model);
		}
	}

	@GetMapping("/{id}")
	String edit(@PathVariable UUID id, Model model) {
		MediaRow m = media.get(id);
		return form(m, m.version(), new MediaForm(m.author(), m.license(), m.sourceUrl(), m.licenseExpiresAt(), m.showsPeople(), m.consentRef()),
				List.of(), model);
	}

	@PostMapping("/{id}")
	String save(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam int version,
			@Valid @ModelAttribute("form") MediaForm form, BindingResult result, Model model, RedirectAttributes flash) {
		if (result.hasErrors()) {
			return form(media.get(id), version, form, messages(result), model);
		}
		try {
			media.update(me, id, version, form);
			flash.addFlashAttribute("notice", "Đã lưu.");
			return "redirect:/cms/media/" + id;
		}
		catch (CmsRuleException ex) {
			return form(media.get(id), version, form, List.of(ex.getMessage()), model);
		}
	}

	@PostMapping("/{id}/remove")
	String remove(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, RedirectAttributes flash) {
		try {
			media.delete(me, id);
			flash.addFlashAttribute("notice", "Đã xóa ảnh.");
			return "redirect:/cms/media";
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
			return "redirect:/cms/media/" + id;
		}
	}

	@GetMapping("/{id}/file")
	ResponseEntity<Resource> file(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean thumb) {
		return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noCache().cachePrivate())
			.body(media.file(id, thumb));
	}

	private void fill(MediaFilter filter, int page, Model model) {
		int safePage = Math.clamp(page, 0, LAST_PAGE);
		List<MediaRow> found = media.search(filter, safePage);
		model.addAttribute("f", filter);
		model.addAttribute("rows", found.stream().limit(MediaService.PAGE_SIZE).toList());
		model.addAttribute("today", MediaService.today());
		model.addAttribute("page", safePage);
		model.addAttribute("hasNext", found.size() > MediaService.PAGE_SIZE && safePage < LAST_PAGE);
	}

	private String form(MediaRow item, int version, MediaForm form, List<String> problems, Model model) {
		model.addAttribute("item", item);
		model.addAttribute("version", version);
		model.addAttribute("m", form);
		model.addAttribute("problems", problems);
		model.addAttribute("maxSize", media.maxSize());
		model.addAttribute("today", MediaService.today());
		model.addAttribute("yesNo", List.of(new Option("true", "Có người"), new Option("false", "Không có người")));
		model.addAttribute("usages", item == null ? List.of() : media.usages(item.id()));
		return "cms/media";
	}

	private static List<String> messages(BindingResult result) {
		return result.getFieldErrors().stream()
			.map(e -> e.isBindingFailure() ? "Giá trị \"" + e.getRejectedValue() + "\" không hợp lệ." : e.getDefaultMessage())
			.distinct().toList();
	}

}

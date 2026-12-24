package vn.hagiang.region.controller;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.hagiang.cms.controller.CleanText;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.region.dto.LocalityForm;
import vn.hagiang.region.dto.LocalityRow;
import vn.hagiang.region.service.RegionService;

@Controller
@RequestMapping("/cms/regions")
class CmsRegionController {

	private final RegionService regions;

	CmsRegionController(RegionService regions) {
		this.regions = regions;
	}

	@InitBinder
	void initBinder(WebDataBinder binder) {
		CleanText.register(binder);
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("regions", regions.regions());
		return "cms/regions";
	}

	@GetMapping("/{id}")
	String detail(@PathVariable UUID id, Model model) {
		model.addAttribute("region", regions.region(id));
		model.addAttribute("localities", regions.localities().stream().filter(l -> l.regionId().equals(id)).toList());
		return "cms/region";
	}

	@PostMapping("/{id}")
	String move(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @RequestParam(required = false) Double lat,
			@RequestParam(required = false) Double lng, RedirectAttributes flash) {
		return act("/cms/regions/" + id, "Đã lưu vị trí.", flash, () -> regions.moveRegion(me, id, lat, lng));
	}

	@PostMapping("/{id}/localities")
	String add(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @Valid LocalityForm form, BindingResult result,
			RedirectAttributes flash) {
		return refuse(result, flash) ? "redirect:/cms/regions/" + id
				: act("/cms/regions/" + id, "Đã thêm làng.", flash, () -> regions.createLocality(me, id, form));
	}

	@GetMapping("/localities/{id}")
	String locality(@PathVariable UUID id, Model model) {
		model.addAttribute("locality", regions.locality(id));
		return "cms/locality";
	}

	@PostMapping("/localities/{id}")
	String save(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, @Valid LocalityForm form, BindingResult result,
			RedirectAttributes flash) {
		return refuse(result, flash) ? "redirect:/cms/regions/localities/" + id
				: act("/cms/regions/localities/" + id, "Đã lưu.", flash, () -> regions.updateLocality(me, id, form));
	}

	@PostMapping("/localities/{id}/remove")
	String remove(@AuthenticationPrincipal CmsPrincipal me, @PathVariable UUID id, RedirectAttributes flash) {
		LocalityRow locality = regions.locality(id);
		String back = act("/cms/regions/" + locality.regionId(), "Đã xóa làng.", flash, () -> regions.deleteLocality(me, id));
		return flash.getFlashAttributes().containsKey("error") ? "redirect:/cms/regions/localities/" + id : back;
	}

	private static boolean refuse(BindingResult result, RedirectAttributes flash) {
		if (result.hasErrors()) {
			FieldError first = result.getFieldErrors().getFirst();
			flash.addFlashAttribute("error", first.isBindingFailure() ? "Giá trị \"" + first.getRejectedValue() + "\" không hợp lệ."
					: first.getDefaultMessage());
		}
		return result.hasErrors();
	}

	private static String act(String url, String done, RedirectAttributes flash, Runnable action) {
		try {
			action.run();
			flash.addFlashAttribute("notice", done);
		}
		catch (CmsRuleException ex) {
			flash.addFlashAttribute("error", ex.getMessage());
		}
		return "redirect:" + url;
	}

}

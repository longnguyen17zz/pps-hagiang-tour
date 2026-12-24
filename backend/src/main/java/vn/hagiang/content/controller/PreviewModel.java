package vn.hagiang.content.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.domain.ContentDraft.Text;
import vn.hagiang.content.dto.ContentItem;
import vn.hagiang.content.dto.Option;
import vn.hagiang.content.service.ContentService;
import vn.hagiang.content.service.MarkdownRenderer;
import vn.hagiang.content.service.SourceService;
import vn.hagiang.media.dto.MediaRow;
import vn.hagiang.region.dto.RegionRow;
import vn.hagiang.region.service.RegionService;

/** UC-03 step 5: one language of the draft, with Markdown already rendered and filtered. */
@Component
class PreviewModel {

	private final MarkdownRenderer markdown;

	private final ContentService contents;

	private final SourceService sources;

	private final RegionService regions;

	PreviewModel(MarkdownRenderer markdown, ContentService contents, SourceService sources, RegionService regions) {
		this.markdown = markdown;
		this.contents = contents;
		this.sources = sources;
		this.regions = regions;
	}

	void fill(Model model, ContentItem item, ContentDraft draft, String locale) {
		boolean vi = "vi".equals(locale);
		Text text = vi ? draft.vi : draft.en;
		List<Block> sections = new ArrayList<>();
		draft.sections.forEach(s -> add(sections, s.key.label(), vi ? s.headingVi : s.headingEn, vi ? s.bodyVi : s.bodyEn));
		List<Block> faqs = new ArrayList<>();
		draft.faqs.forEach(f -> add(faqs, null, vi ? f.questionVi : f.questionEn, vi ? f.answerVi : f.answerEn));
		model.addAttribute("item", item);
		model.addAttribute("vi", vi);
		model.addAttribute("text", text);
		model.addAttribute("body", markdown.toHtml(text.body));
		model.addAttribute("sections", sections);
		model.addAttribute("faqs", faqs);
		Map<UUID, MediaRow> media = contents.photos(draft);
		model.addAttribute("media", media);
		model.addAttribute("photos", draft.photos.stream().filter(p -> media.containsKey(p.mediaId)).toList());
		model.addAttribute("draft", draft);
		// Type and title only: collectedBy is a person's name (UC-17 A1).
		model.addAttribute("sources", sources.get(draft.sourceIds).stream()
			.map(s -> new Option(s.type().label(), s.title())).toList());
		Map<UUID, String> regionNames = regions.regions().stream()
			.collect(Collectors.toMap(RegionRow::id, r -> vi ? r.nameVi() : r.nameEn()));
		model.addAttribute("regionNames", regionNames);
		model.addAttribute("placeNames", draft.itinerary == null ? Map.of()
				: contents.placeOptions().stream().collect(Collectors.toMap(o -> UUID.fromString(o.id()), Option::label)));
	}

	private void add(List<Block> blocks, String label, String heading, String body) {
		if (body != null) {
			blocks.add(new Block(label, heading, markdown.toHtml(body)));
		}
	}

	record Block(String label, String heading, String html) {
	}

}

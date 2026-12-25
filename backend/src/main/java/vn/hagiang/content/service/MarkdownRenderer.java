package vn.hagiang.content.service;

import java.util.Set;

import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

/**
 * UC-03 A5: the only way Markdown becomes HTML. Raw HTML is dropped, links keep
 * only safe protocols, and images are dropped because photos must come from the
 * media library, where author and license are recorded (FR-CMS-05).
 */
@Component
public class MarkdownRenderer {

	/** Rendering is recursive: thousands of nested quotes or emphases would overflow the stack. */
	private static final int MAX_NESTING = 50;

	private final Parser parser = Parser.builder().maxOpenBlockParsers(MAX_NESTING).maxInlineNesting(MAX_NESTING).build();

	private final HtmlRenderer renderer = HtmlRenderer.builder().escapeHtml(true).sanitizeUrls(true)
		.nodeRendererFactory(context -> new Dropped()).build();

	public String toHtml(String markdown) {
		return markdown == null ? "" : renderer.render(parser.parse(markdown));
	}

	private static class Dropped implements NodeRenderer {

		@Override
		public Set<Class<? extends Node>> getNodeTypes() {
			return Set.of(HtmlBlock.class, HtmlInline.class, Image.class);
		}

		@Override
		public void render(Node node) {
			// Nothing: that is the point.
		}

	}

}

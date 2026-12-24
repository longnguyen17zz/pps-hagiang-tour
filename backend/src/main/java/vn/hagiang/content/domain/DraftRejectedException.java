package vn.hagiang.content.domain;

import java.util.List;

import vn.hagiang.cms.domain.CmsRuleException;

/** The draft was not saved. The form shows every problem and keeps what was typed. */
public class DraftRejectedException extends CmsRuleException {

	private final List<String> problems;

	public DraftRejectedException(List<String> problems) {
		super(String.join(" ", problems));
		this.problems = List.copyOf(problems);
	}

	public List<String> problems() {
		return problems;
	}

}

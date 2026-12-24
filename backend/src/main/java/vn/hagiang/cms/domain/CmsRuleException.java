package vn.hagiang.cms.domain;

/** A business rule refused the action. The message is shown to the CMS user. */
public class CmsRuleException extends RuntimeException {

	public CmsRuleException(String message) {
		super(message);
	}

}

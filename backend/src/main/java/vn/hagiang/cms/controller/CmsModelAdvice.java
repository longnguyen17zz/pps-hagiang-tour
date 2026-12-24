package vn.hagiang.cms.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import vn.hagiang.cms.domain.CmsPrincipal;

@ControllerAdvice(basePackageClasses = CmsModelAdvice.class)
class CmsModelAdvice {

	/** The signed-in user, for the menu in every template. */
	@ModelAttribute("me")
	CmsPrincipal me(@AuthenticationPrincipal CmsPrincipal principal) {
		return principal;
	}

}

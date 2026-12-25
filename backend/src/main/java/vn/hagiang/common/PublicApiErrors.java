package vn.hagiang.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** RFC 9457. NFR-SEC-01: what went wrong inside is only in the log. */
@RestControllerAdvice(annotations = PublicApi.class)
class PublicApiErrors extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	ProblemDetail notPublic(NotPublicException ex) {
		return ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
	}

	@ExceptionHandler
	ProblemDetail unexpected(RuntimeException ex) {
		logger.error("Public API request failed", ex);
		return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
	}

}

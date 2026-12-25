package vn.hagiang.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Turns away files from people who are not signed in, without reading them. Every
 * security chain needs it before its CSRF check, which would first have the whole
 * upload written to disk, looking for its token.
 */
public class UploadFilter extends OncePerRequestFilter {

	private final String loginPage;

	/** @param loginPage where to send the visitor, or null to answer 401 */
	public UploadFilter(String loginPage) {
		this.loginPage = loginPage;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String type = request.getContentType();
		if (type == null || !type.regionMatches(true, 0, "multipart/", 0, 10)
				|| SecurityContextHolder.getContext().getAuthentication() != null) {
			chain.doFilter(request, response);
		}
		else if (loginPage != null) {
			response.sendRedirect(request.getContextPath() + loginPage);
		}
		else {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		}
	}

}

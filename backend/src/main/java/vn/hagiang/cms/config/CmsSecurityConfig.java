package vn.hagiang.cms.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;
import org.springframework.web.filter.OncePerRequestFilter;

import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.repository.CmsUserRepository;
import vn.hagiang.cms.service.CmsLoginService;

/** Everything under /cms. Visitor accounts (P1) get their own chain and cannot enter here. */
@Configuration(proxyBeanMethods = false)
class CmsSecurityConfig {

	@Bean
	@Order(1)
	SecurityFilterChain cmsSecurity(HttpSecurity http, CmsLoginService logins, CmsUserRepository users) throws Exception {
		http.securityMatcher("/cms", "/cms/**")
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/cms/login", "/cms/set-password", "/cms/assets/**").permitAll()
				.requestMatchers("/cms/users/**").hasRole("ADMIN")
				.requestMatchers("/cms/audit/**").hasAnyRole("ADMIN", "PUBLISHER")
				.requestMatchers("/cms/reviews/**").hasRole("PUBLISHER")
				.requestMatchers("/cms/content/**", "/cms/sources/**", "/cms/regions/**", "/cms/media/**").hasAnyRole("EDITOR", "PUBLISHER")
				.anyRequest().authenticated())
			.authenticationProvider(new CmsAuthenticationProvider(logins))
			.formLogin(form -> form.loginPage("/cms/login").usernameParameter("email").defaultSuccessUrl("/cms", true)
				.failureUrl("/cms/login?error"))
			.logout(logout -> logout.logoutUrl("/cms/logout").logoutSuccessUrl("/cms/login?logout"))
			.exceptionHandling(e -> e.accessDeniedPage("/cms/denied"))
			.headers(headers -> headers
				.contentSecurityPolicy(csp -> csp.policyDirectives(
						"default-src 'self'; object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'"))
				.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN)))
			.addFilterBefore(new UploadFilter(), CsrfFilter.class)
			.addFilterBefore(new StaleSessionFilter(users), AuthorizationFilter.class);
		return http.build();
	}

	/** Set here rather than in application.yml, which Spring Session ignores outside the embedded server. */
	@Bean
	CookieSerializer cookieSerializer(@Value("${cms.cookie-secure}") boolean secure) {
		DefaultCookieSerializer cookie = new DefaultCookieSerializer();
		cookie.setCookieName("HG_CMS");
		cookie.setCookiePath("/cms");
		cookie.setUseHttpOnlyCookie(true);
		cookie.setUseSecureCookie(secure);
		cookie.setSameSite("Lax");
		return cookie;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	private record CmsAuthenticationProvider(CmsLoginService logins) implements AuthenticationProvider {

		@Override
		public Authentication authenticate(Authentication request) {
			CmsPrincipal principal = logins.login(request.getName(), String.valueOf(request.getCredentials()))
				.orElseThrow(() -> new BadCredentialsException("CMS login refused"));
			return UsernamePasswordAuthenticationToken.authenticated(principal, null,
					principal.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
		}

		@Override
		public boolean supports(Class<?> type) {
			return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
		}

	}

	/**
	 * Files from strangers are turned away unread. The CSRF check comes next and would
	 * first have the whole upload written to disk, looking for its token.
	 */
	private static class UploadFilter extends OncePerRequestFilter {

		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
				throws ServletException, IOException {
			String type = request.getContentType();
			if (type != null && type.regionMatches(true, 0, "multipart/", 0, 10)
					&& SecurityContextHolder.getContext().getAuthentication() == null) {
				response.sendRedirect(request.getContextPath() + "/cms/login");
				return;
			}
			chain.doFilter(request, response);
		}

	}

	/** UC-21 A4: a disabled account, new password or new roles end the open session on its next request. */
	private static class StaleSessionFilter extends OncePerRequestFilter {

		private final CmsUserRepository users;

		StaleSessionFilter(CmsUserRepository users) {
			this.users = users;
		}

		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
				throws ServletException, IOException {
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();
			if (auth != null && auth.getPrincipal() instanceof CmsPrincipal me
					&& users.findById(me.id()).filter(u -> u.active() && u.stamp().equals(me.stamp())).isEmpty()) {
				new SecurityContextLogoutHandler().logout(request, response, auth);
				response.sendRedirect(request.getContextPath() + "/cms/login?expired");
				return;
			}
			chain.doFilter(request, response);
		}

	}

}

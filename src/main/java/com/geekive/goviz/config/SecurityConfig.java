package com.geekive.goviz.config;

import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.session.web.http.CookieHttpSessionIdResolver;
import org.springframework.session.web.http.DefaultCookieSerializer;
import org.springframework.web.filter.OncePerRequestFilter;

import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.auth.AccountStore;
import com.geekive.goviz.auth.AttemptLimits;
import com.geekive.goviz.auth.LoginHistory;
import com.geekive.goviz.auth.LoginHistory.Event;

@Configuration
public class SecurityConfig {
	@Bean
	PasswordEncoder passwordEncoder() {
		return new Pbkdf2PasswordEncoder("", 16, 600000,
				Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
	}

	@Bean
	DefaultCookieSerializer sessionCookie() {
		var cookie = new DefaultCookieSerializer();
		cookie.setCookieName("GOVIZ_SESSION");
		cookie.setUseHttpOnlyCookie(true);
		cookie.setSameSite("Lax");
		return cookie;
	}

	@Bean
	CookieHttpSessionIdResolver sessionIdResolver(DefaultCookieSerializer cookie) {
		var resolver = new CookieHttpSessionIdResolver();
		resolver.setCookieSerializer(cookie);
		return resolver;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, AccountStore accounts,
			AttemptLimits limits, LoginHistory history, SettingsMapper settings) throws Exception {
		http.addFilterBefore(new OncePerRequestFilter() {
			@Override
			protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
					throws IOException, ServletException {
				if ("POST".equals(req.getMethod()) && "/login".equals(req.getServletPath())) {
					String email = AccountStore.normalize(java.util.Objects.toString(req.getParameter("username"), ""));
					if (email.length() > 254 || !limits.allow("login-ip:" + req.getRemoteAddr(), 50, 300)
							|| !limits.allow("login:" + email, 10, 300)) {
						res.sendRedirect(req.getContextPath() + "/login?limited");
						return;
					}
				}
				chain.doFilter(req, res);
			}
		}, UsernamePasswordAuthenticationFilter.class);

		http.addFilterBefore(new OncePerRequestFilter() {
			@Override
			protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
					throws IOException, ServletException {
				var auth = SecurityContextHolder.getContext().getAuthentication();
				if (auth != null && auth.getPrincipal() instanceof org.springframework.security.core.userdetails.UserDetails) {
					String expected = "VERSION_" + accounts.activeVersion(auth.getName());
					if (auth.getAuthorities().stream().noneMatch(a -> expected.equals(a.getAuthority()))) {
						SecurityContextHolder.clearContext();
						if (req.getSession(false) != null) req.getSession(false).invalidate();
						res.sendRedirect(req.getContextPath() + "/login");
						return;
					}
				}
				chain.doFilter(req, res);
			}
		}, AuthorizationFilter.class);

		return http.authorizeHttpRequests(auth -> auth
				.requestMatchers(HttpMethod.GET, "/login", "/signup", "/reset", "/css/goviz.css",
						"/js/loading.js", "/images/favicon.svg", "/fonts/PretendardVariable.woff2").permitAll()
				.requestMatchers(HttpMethod.POST, "/login", "/signup", "/reset").permitAll()
				.requestMatchers(request -> request.getDispatcherType() == DispatcherType.FORWARD
						&& "/WEB-INF/jsp/account.jsp".equals(request.getServletPath())).permitAll()
				.requestMatchers("/filters", "/filters/**").access((authentication, context) -> {
					String ip = context.getRequest().getRemoteAddr();
					boolean local = "127.0.0.1".equals(ip) || "::1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip);
					return new AuthorizationDecision(local && authentication.get().getAuthorities().stream()
							.anyMatch(a -> "USER".equals(a.getAuthority())) && settings.isAdmin(authentication.get().getName()));
				})
				.anyRequest().authenticated())
				.requestCache(cache -> cache.disable())
				.formLogin(login -> login.loginPage("/login")
						.successHandler((req, res, auth) -> {
							history.record(auth.getName(), Event.SUCCESS, req);
							res.sendRedirect(req.getContextPath() + "/");
						})
						.failureHandler((req, res, error) -> {
							history.record(req.getParameter("username"), Event.FAILURE, req);
							res.sendRedirect(req.getContextPath() + "/login?error");
						}))
				.logout(logout -> logout.logoutUrl("/logout")
						.logoutSuccessHandler((req, res, auth) -> {
							if (auth != null) history.record(auth.getName(), Event.LOGOUT, req);
							res.sendRedirect(req.getContextPath() + "/login?logout");
						}))
				.httpBasic(basic -> basic.disable())
				.build();
	}
}

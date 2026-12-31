package com.geekive.goviz.auth;

import java.security.Principal;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.session.web.http.HttpSessionIdResolver;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AccountController {
	private final Verification verification;
	private final HttpSessionIdResolver sessions;

	public AccountController(Verification verification, HttpSessionIdResolver sessions) {
		this.sessions = sessions;
		this.verification = verification;
	}

	@GetMapping({"/login", "/signup", "/reset"})
	String page(HttpServletRequest request, HttpServletResponse response, Principal principal, Model model) {
		// JSP forward가 응답을 먼저 닫을 수 있어 최초 세션 쿠키를 미리 기록한다.
		var session = request.getSession();
		if (session.isNew()) sessions.setSessionId(request, response, session.getId());
		return view(model, request.getServletPath().substring(1), principal == null ? "" : principal.getName(), false, "");
	}

	private String view(Model model, String mode, String email, boolean sent, String message) {
		model.addAttribute("mode", mode);
		model.addAttribute("email", email);
		model.addAttribute("sent", sent);
		if (!sent) model.addAttribute("verified", false);
		model.addAttribute("message", message);
		return "account";
	}

	@PostMapping({"/signup", "/reset"})
	String submit(HttpServletRequest request, Model model, @RequestParam String email,
			@RequestParam(defaultValue = "") String code, @RequestParam(defaultValue = "") String password,
			@RequestParam(defaultValue = "") String confirm, @RequestParam(defaultValue = "") String name,
			@RequestParam(defaultValue = "send") String action) {
		String mode = request.getServletPath().substring(1);
		boolean signup = mode.equals("signup");
		email = AccountStore.normalize(email);
		name = name.strip();
		if (email.length() > 254 || !email.matches("[a-z0-9_+%-]+(?:[.][a-z0-9_+%-]+)*@[a-z0-9-]+(?:[.][a-z0-9-]+)+"))
			return view(model, mode, "", false, "이메일 주소를 확인해 주세요.");
		try {
			var session = request.getSession();
			String key = "goviz.verified." + mode;
			if ("send".equals(action) || "resend".equals(action)) {
				session.removeAttribute(key);
				verification.send(email, signup);
				model.addAttribute("resent", "resend".equals(action));
				return view(model, mode, email, true, "");
			}
			if ("verify".equals(action)) {
				var result = code.matches("[0-9]{8}") ? verification.verify(email, signup, code) : null;
				if (result == null)
					return view(model, mode, email, true, "인증번호가 틀렸거나 만료되었습니다. 5회 오류 시 다시 받아 주세요.");
				session.setAttribute(key, result);
				model.addAttribute("verified", true);
				return view(model, mode, email, true, "");
			}
			if (!"finish".equals(action) || !(session.getAttribute(key) instanceof Verification.Grant grant)
					|| !grant.valid(email, signup))
				return view(model, mode, email, false, "이메일 인증을 다시 진행해 주세요.");

			model.addAttribute("verified", true);
			model.addAttribute("displayName", name);
			if (signup && (name.isBlank() || name.length() > 30 || name.codePoints().anyMatch(Character::isISOControl)))
				return view(model, mode, email, true, "이름 또는 닉네임을 1~30자로 입력해 주세요.");
			if (password.isBlank() || password.codePointCount(0, password.length()) < 12 || password.length() > 128)
				return view(model, mode, email, true, "비밀번호는 12~128자로 입력해 주세요.");
			if (!password.equals(confirm)) return view(model, mode, email, true, "비밀번호가 일치하지 않습니다.");
			session.removeAttribute(key);
			verification.finish(grant, password, name);
			session.invalidate();
			return "redirect:/login?" + (signup ? "joined" : "changed");
		} catch (MessagingException e) {
			return view(model, mode, email, false, "인증 메일을 보내지 못했습니다. 잠시 후 다시 시도해 주세요.");
		} catch (IllegalArgumentException e) {
			return view(model, mode, email, false, e.getMessage());
		} catch (DuplicateKeyException | IllegalStateException e) {
			return view(model, mode, email, false, "계정 상태가 변경되었습니다. 처음부터 다시 시도해 주세요.");
		}
	}
}

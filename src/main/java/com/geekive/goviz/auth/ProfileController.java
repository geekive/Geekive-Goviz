package com.geekive.goviz.auth;

import java.io.IOException;
import java.nio.file.Files;
import java.security.Principal;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.geekive.goviz.mapper.ProfileMapper;

@RestController
@RequestMapping("/account")
public class ProfileController {
	private final ProfileMapper profiles;
	private final ProfilePhotos photos;
	private final AccountStore accounts;
	private final AttemptLimits limits;

	ProfileController(ProfileMapper profiles, ProfilePhotos photos, AccountStore accounts, AttemptLimits limits) {
		this.profiles = profiles;
		this.photos = photos;
		this.accounts = accounts;
		this.limits = limits;
	}

	@GetMapping("/photo")
	public ResponseEntity<byte[]> photo(Principal user) throws IOException {
		var file = photos.path(profiles.accountUid(user.getName()));
		boolean custom = Files.isRegularFile(file);
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.contentType(custom ? MediaType.IMAGE_JPEG : MediaType.valueOf("image/svg+xml"))
				.body(custom ? Files.readAllBytes(file) : new ClassPathResource("static/images/avatar.svg").getContentAsByteArray());
	}

	@PostMapping("/profile")
	@Transactional(rollbackFor = IOException.class)
	public Map<String,String> update(Principal user, @RequestParam("name") String name,
			@RequestParam(value="photo", required=false) MultipartFile photo,
			@RequestParam(value="remove", defaultValue="false") boolean remove) throws IOException {
		name = name.strip();
		if (name.isBlank() || name.length() > 30 || name.codePoints().anyMatch(Character::isISOControl))
			throw new IllegalArgumentException("이름 또는 닉네임을 1~30자로 입력해 주세요.");
		boolean upload = photo != null && !photo.isEmpty();
		if (remove && upload) throw new IllegalArgumentException("사진 변경 또는 기본 이미지 중 하나를 선택해 주세요.");
		byte[] bytes = upload ? photos.thumbnail(photo) : null;
		String email = user.getName();
		profiles.rename(email, name);
		if (upload || remove) photos.replace(profiles.accountUid(email), bytes);
		return Map.of("name", name);
	}

	@PostMapping("/password")
	public ResponseEntity<Void> password(Authentication auth, @RequestParam("current") String current,
			@RequestParam("password") String password, @RequestParam("confirm") String confirm,
			HttpServletRequest request, HttpServletResponse response) {
		if (!limits.allow("password:" + auth.getName(), 5, 300))
			throw new IllegalArgumentException("시도 횟수를 초과했습니다. 5분 뒤에 다시 시도해 주세요.");
		var updated = accounts.changePassword(auth, current, password, confirm);
		var token = UsernamePasswordAuthenticationToken.authenticated(updated, null, updated.getAuthorities());
		token.eraseCredentials();
		request.changeSessionId();
		var context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(token);
		SecurityContextHolder.setContext(context);
		new HttpSessionSecurityContextRepository().saveContext(context, request, response);
		return ResponseEntity.noContent().build();
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String,String>> invalid(IllegalArgumentException e) {
		return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
	}
}

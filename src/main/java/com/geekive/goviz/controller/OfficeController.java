package com.geekive.goviz.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.geekive.goviz.common.Util;
import com.geekive.goviz.mapper.OfficeMapper;
import com.geekive.goviz.mapper.OfficeMapper.*;
import com.geekive.goviz.mapper.SettingsMapper;

@RestController
@RequestMapping("/office")
public class OfficeController {
	private final OfficeMapper office;
	private final SettingsMapper settings;

	public OfficeController(OfficeMapper office, SettingsMapper settings) {
		this.office = office;
		this.settings = settings;
	}

	private void require(Principal user, boolean ownerOnly) {
		if (!settings.isAdmin(user.getName()) && (ownerOnly || !office.manager(user.getName())))
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
	}

	private static void check(boolean ok, String message) {
		if (!ok) throw new IllegalArgumentException(message);
	}

	private static String field(String value, int max, boolean required) {
		String text = value == null ? "" : value.strip();
		check(!required || !text.isEmpty(), "필수 항목을 입력해 주세요.");
		check(text.length() <= max && text.codePoints().noneMatch(Character::isISOControl), "문자 수 또는 입력 형식을 확인해 주세요.");
		return text.isEmpty() ? null : text;
	}

	private static void money(Long amount) {
		check(amount == null || (amount >= 0 && amount <= 999999999999999L), "금액은 0원부터 15자리까지 입력해 주세요.");
	}

	private static void dates(LocalDate start, LocalDate end) {
		check(start == null || start.getYear() >= 1000 && start.getYear() <= 9999, "시작 날짜를 확인해 주세요.");
		check(end == null || end.getYear() >= 1000 && end.getYear() <= 9999, "종료 날짜를 확인해 주세요.");
		check(start == null || end == null || !end.isBefore(start), "종료 날짜가 시작 날짜보다 빠릅니다.");
	}

	private static LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Seoul")); }

	private static void saved(int count) {
		if (count != 1) throw new ResponseStatusException(HttpStatus.CONFLICT);
	}

	@GetMapping("/members")
	public List<Map<String,Object>> members(Principal user) {
		require(user, true);
		return office.members();
	}

	public record MemberChange(String id, long revision, String action, String role) {}

	@PostMapping("/members")
	public void change(Principal user, @RequestBody MemberChange change) {
		require(user, true);
		String from = "ACTIVE", status = "ACTIVE", role = "USER";
		switch (field(change.action(), 15, true)) {
			case "approve" -> from = "PENDING";
			case "reject" -> { from = "PENDING"; status = "REJECTED"; }
			case "suspend" -> status = "SUSPENDED";
			case "restore" -> from = "SUSPENDED";
			case "reconsider" -> { from = "REJECTED"; status = "PENDING"; }
			case "role" -> {
				role = field(change.role(), 10, true);
				check(Set.of("ADMIN","USER").contains(role), "권한을 확인해 주세요.");
			}
			default -> throw new IllegalArgumentException("지원하지 않는 변경입니다.");
		}
		saved(office.changeMember(change.id(), change.revision(), from, status, role));
	}

	@GetMapping("/company")
	public Map<String,Object> company(Principal user) {
		require(user, false);
		var result = office.company();
		return result == null ? Map.of() : result;
	}

	@PostMapping("/company")
	public void saveCompany(Principal user, @RequestBody Company data) {
		require(user, false);
		String no = field(data.businessNo(), 12, false);
		if (no != null) {
			check(no.matches("[0-9]{3}-?[0-9]{2}-?[0-9]{5}"), "사업자등록번호 10자리를 확인해 주세요.");
			no = no.replace("-", "");
		}
		money(data.sales());
		check(data.headcount() == null || data.headcount() >= 0, "인원수를 확인해 주세요.");
		dates(data.founded(), today());
		var row = new Company(field(data.name(),100,true), no, field(data.ceo(),50,false),
			field(data.address(),200,false), data.founded(), field(data.size(),25,false), data.sales(),
			data.headcount(), field(data.grade(),25,false), data.revision());
		saved(row.revision() == 0 ? office.createCompany(row) : office.updateCompany(row));
	}

	@GetMapping("/credentials")
	public List<Map<String,Object>> credentials(Principal user) {
		require(user, false);
		return office.credentials();
	}

	@PostMapping("/credentials")
	public void saveCredential(Principal user, @RequestBody Credential data) {
		require(user, false);
		dates(data.issued(), data.expires());
		dates(data.issued(), today());
		boolean add = data.id() == null;
		var row = new Credential(add ? Util.generateUID("CRT") : data.id(), field(data.kind(),25,true),
			field(data.title(),120,true), field(data.code(),40,false), field(data.issuer(),100,false),
			field(data.certNo(),80,false), data.issued(), data.expires(), data.revision());
		saved(add ? office.addCredential(row) : office.updateCredential(row));
	}

	@GetMapping("/performance")
	public List<Map<String,Object>> performances(Principal user) {
		require(user, false);
		return office.performances();
	}

	@PostMapping("/performance")
	public void savePerformance(Principal user, @RequestBody Performance data) {
		require(user, false);
		check(data.completed() != null && !data.completed().isAfter(today()), "완료된 사업의 완료일을 입력해 주세요.");
		dates(data.started(), data.completed());
		check(data.amount() != null, "계약금액을 입력해 주세요.");
		money(data.amount());
		boolean add = data.id() == null;
		var row = new Performance(add ? Util.generateUID("PRF") : data.id(), field(data.title(),160,true),
			field(data.client(),100,true), field(data.workType(),30,false), data.amount(),
			data.started(), data.completed(), data.revision());
		saved(add ? office.addPerformance(row) : office.updatePerformance(row));
	}

	public record Removal(String id, long revision) {}

	@PostMapping("/{kind:credentials|performance}/remove")
	public void remove(Principal user, @PathVariable("kind") String kind, @RequestBody Removal data) {
		require(user, false);
		saved("credentials".equals(kind) ? office.removeCredential(data.id(), data.revision())
				: office.removePerformance(data.id(), data.revision()));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String,String> badInput(IllegalArgumentException error) {
		return Map.of("message", error.getMessage());
	}

	@ExceptionHandler(DuplicateKeyException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public void duplicate() {}
}

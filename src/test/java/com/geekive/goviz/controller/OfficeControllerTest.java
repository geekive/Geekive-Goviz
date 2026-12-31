package com.geekive.goviz.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.geekive.goviz.mapper.OfficeMapper;
import com.geekive.goviz.mapper.OfficeMapper.*;
import com.geekive.goviz.mapper.SettingsMapper;
import com.geekive.goviz.controller.OfficeController.MemberChange;

class OfficeControllerTest {
	private final OfficeMapper mapper = mock(OfficeMapper.class);
	private final SettingsMapper settings = mock(SettingsMapper.class);
	private final OfficeController office = new OfficeController(mapper, settings);
	private final Principal user = () -> "staff@example.invalid";

	@Test void regularUsersCannotReadOrWriteCompanyData() {
		assertEquals(403, assertThrows(ResponseStatusException.class, () -> office.company(user)).getStatusCode().value());
		assertThrows(ResponseStatusException.class, () -> office.performances(user));
		assertThrows(ResponseStatusException.class, () -> office.credentials(user));
		assertThrows(ResponseStatusException.class, () -> office.saveCompany(user, null));
		assertThrows(ResponseStatusException.class, () -> office.remove(user,"credentials",null));
	}

	@Test void managerCannotManageUsers() {
		when(mapper.manager(user.getName())).thenReturn(true);
		assertEquals(Map.of(), office.company(user));
		assertThrows(ResponseStatusException.class, () -> office.members(user));
		assertThrows(ResponseStatusException.class, () -> office.change(user, new MemberChange("a",1,"approve",null)));
	}

	@Test void approvalAlwaysGrantsLowestPrivilegeAndConflictingChangesFail() {
		when(settings.isAdmin(user.getName())).thenReturn(true);
		when(mapper.changeMember("a",1,"PENDING","ACTIVE","USER")).thenReturn(1,0);
		var request = new MemberChange("a",1,"approve","ADMIN");
		office.change(user,request);
		assertEquals(409, assertThrows(ResponseStatusException.class, () -> office.change(user,request)).getStatusCode().value());
		assertThrows(IllegalArgumentException.class, () -> office.change(user,new MemberChange("a",2,"role","SUPER_ADMIN")));
	}

	@Test void companyNormalizesBusinessNumberAndRejectsBadValues() {
		when(mapper.manager(user.getName())).thenReturn(true);
		when(mapper.createCompany(any())).thenReturn(1);
		office.saveCompany(user,new Company(" demo ","123-45-67890",null,null,null,null,0L,0,null,0));
		verify(mapper).createCompany(new Company("demo","1234567890",null,null,null,null,0L,0,null,0));
		assertThrows(IllegalArgumentException.class, () -> office.saveCompany(user,
			new Company("demo","123",null,null,null,null,null,null,null,0)));
	}

	@Test void invalidPeriodsAndNegativeAmountsAreRejected() {
		when(settings.isAdmin(user.getName())).thenReturn(true);
		var day = LocalDate.of(2020,1,1);
		assertThrows(IllegalArgumentException.class, () -> office.saveCredential(user,
			new Credential(null,"type","name",null,null,null,day,day.minusDays(1),0)));
		assertThrows(IllegalArgumentException.class, () -> office.savePerformance(user,
			new Performance(null,"name","client",null,-1L,null,day,0)));
		verifyNoInteractions(mapper);
	}
}

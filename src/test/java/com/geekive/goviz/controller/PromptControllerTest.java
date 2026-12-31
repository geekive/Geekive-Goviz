package com.geekive.goviz.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.security.Principal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.geekive.goviz.controller.PromptController.Edit;
import com.geekive.goviz.mapper.*;
import com.geekive.goviz.mapper.PromptMapper.Stored;
import com.geekive.goviz.recommendation.PromptService;
import com.geekive.goviz.recommendation.PromptService.*;
import org.mockito.ArgumentCaptor;

class PromptControllerTest {
	private final PromptMapper mapper = mock(PromptMapper.class);
	private final OfficeMapper office = mock(OfficeMapper.class);
	private final SettingsMapper settings = mock(SettingsMapper.class);
	private final PromptService prompts = new PromptService(mapper);
	private final PromptController controller = new PromptController(prompts, office, settings);
	private final Principal user = () -> "staff@example.invalid";
	private final Settings blank = new Settings("",Map.of());

	@Test void regularUserCannotReadOrSave() {
		assertEquals(403,assertThrows(ResponseStatusException.class, () -> controller.read(user)).getStatusCode().value());
		assertThrows(ResponseStatusException.class, () -> controller.save(user,new Edit(blank,blank)));
		verifyNoInteractions(mapper);
	}

	@Test void selectedItemsAndAdditionalInstructionsAreCombinedInOrder() {
		when(office.manager(user.getName())).thenReturn(true);
		when(mapper.lock()).thenReturn(new Stored("","{}"));
		var data = new Settings("장기 계약 우선", Map.of(
			"technology", new Choice(List.of("Java","Kotlin"),List.of("Kotlin","Scala")),
			"avoid",new Choice(List.of("상시 상주"),List.of())));
		controller.save(user,new Edit(blank,data));
		var captor = ArgumentCaptor.forClass(Stored.class);
		verify(mapper).save(captor.capture());
		when(mapper.read()).thenReturn(captor.getValue());
		assertEquals(data,controller.read(user).settings());
		String prompt = prompts.forAnalysis();
		assertTrue(prompt.contains("[보유 기술] Java, Kotlin"));
		assertTrue(prompt.contains("[기피 조건] 상시 상주"));
		assertFalse(prompt.contains("Scala"));
		assertFalse(prompt.contains("Spring"));
		assertTrue(prompt.endsWith("장기 계약 우선"));
	}

	@Test void oldTextAndOptionsOnlyAreSupported() {
		when(settings.isAdmin(user.getName())).thenReturn(true);
		var old = new Stored("기존 내용","{}");
		when(mapper.read()).thenReturn(old);
		when(mapper.lock()).thenReturn(old);
		var data = new Settings("",Map.of("work",new Choice(List.of("고도화"),List.of())));
		assertEquals(data,controller.save(user,new Edit(controller.read(user).settings(),data)).settings());
	}

	@Test void rejectsUnknownOptionsDuplicatesAndOverlongValues() {
		for (var choice : List.of(new Choice(List.of("unknown"), List.of()),
				new Choice(List.of(),List.of("java")), new Choice(List.of(),List.of("x","X")),
				new Choice(List.of(),List.of("x".repeat(61))))) {
			var data = new Settings("", Map.of("technology", choice));
			assertThrows(ResponseStatusException.class, () -> prompts.save(blank,data));
		}
		assertThrows(ResponseStatusException.class, () -> prompts.save(blank,new Settings("가".repeat(10001),Map.of())));
		verifyNoInteractions(mapper);
	}

	@Test void removingDefaultsAndCustomItemsSurvivesReloadAndSupportsAddingBack() {
		var old = new Stored("", "{\"technology\":{\"selected\":[\"Java\",\"Kotlin\"],\"custom\":[\"Kotlin\"]}}");
		when(mapper.read()).thenReturn(old);
		when(mapper.lock()).thenReturn(old);
		var before = prompts.read();
		assertTrue(before.options().get("technology").removed().isEmpty());
		var removed = new Settings("", Map.of("technology",new Choice(List.of(),List.of(),List.of("Java"))));
		prompts.save(before, removed);
		var captor = ArgumentCaptor.forClass(Stored.class);
		verify(mapper).save(captor.capture());
		when(mapper.read()).thenReturn(captor.getValue());
		when(mapper.lock()).thenReturn(captor.getValue());
		assertEquals(removed, prompts.read());
		assertEquals("", prompts.forAnalysis());
		var restored = new Settings("", Map.of("technology",new Choice(List.of("Java"),List.of())));
		assertEquals(restored, prompts.save(removed, restored));
	}

	@Test void rejectsSelectedDeletedDefaultsAndInvalidRemoval() {
		for (var removed : List.of(List.of("Java"), List.of("Unknown"))) {
			var choice = new Choice(List.of("Java"),List.of(),removed);
			assertThrows(ResponseStatusException.class, () -> prompts.save(blank,new Settings("",Map.of("technology",choice))));
		}
		verifyNoInteractions(mapper);
	}

	@Test void staleWriteDoesNotReplaceAnotherManagersSelections() {
		when(mapper.lock()).thenReturn(new Stored("", "{\"technology\":{\"selected\":[\"Java\"],\"custom\":[]}}"));
		assertEquals(409, assertThrows(ResponseStatusException.class,
				() -> prompts.save(blank,new Settings("test",Map.of()))).getStatusCode().value());
		verify(mapper,never()).save(any());
	}
}

package com.geekive.goviz.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import com.geekive.goviz.mapper.ProfileMapper;

class ProfileTest {
	@TempDir Path root;

	@Test
	void acceptsRealImageAndReplacesOnlyOwnFile() throws Exception {
		var photos = new ProfilePhotos(root.toString());
		var content = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(600,400,BufferedImage.TYPE_INT_RGB), "png", content);
		var upload = new MockMultipartFile("photo", "../other.png", "image/png", content.toByteArray());
		byte[] jpeg = photos.thumbnail(upload);
		String id = "USR-abcdef";
		photos.replace(id, jpeg);
		photos.replace(id, jpeg);
		var image = ImageIO.read(photos.path(id).toFile());
		assertEquals(320, image.getWidth());
		assertEquals(320, image.getHeight());
		assertFalse(Files.exists(photos.path("USR-123456")));
		photos.replace(id, null);
		assertFalse(Files.exists(photos.path(id)));
	}

	@Test
	void invalidFilesAndPathsAreRejected() {
		var photos = new ProfilePhotos(root.toString());
		assertThrows(IllegalStateException.class, () -> photos.path("../untrusted"));
		assertThrows(IllegalArgumentException.class, () -> photos.thumbnail(
				new MockMultipartFile("photo","test.png","image/png",new byte[]{0,1})));
		assertThrows(IllegalArgumentException.class, () -> photos.thumbnail(
				new MockMultipartFile("photo", new byte[5*1024*1024+1])));
	}

	@Test
	void invalidProfileDoesNotChangeName() {
		var mapper = mock(ProfileMapper.class);
		var controller = new ProfileController(mapper, new ProfilePhotos(root.toString()), null, null);
		assertThrows(IllegalArgumentException.class, () -> controller.update(()->"member", "  ", null, false));
		assertThrows(IllegalArgumentException.class, () -> controller.update(()->"member","x", new MockMultipartFile("photo",new byte[]{1}),false));
		verifyNoInteractions(mapper);
	}

	@Test
	void changeRequiresCurrentPasswordAndMatchingNewValue() {
		var encoder = mock(PasswordEncoder.class);
		var store = spy(new AccountStore(mock(JdbcTemplate.class), encoder));
		var user = User.withUsername("member").password("hash").authorities("USER","VERSION_2").build();
		var auth = UsernamePasswordAuthenticationToken.authenticated(user,null,user.getAuthorities());
		doReturn(2L).when(store).version("member");
		doReturn(user).when(store).loadUserByUsername("member");
		String old = UUID.randomUUID().toString();
		String next = UUID.randomUUID().toString();
		when(encoder.matches(old,"hash")).thenReturn(true);
		assertThrows(IllegalArgumentException.class, () -> store.changePassword(auth,"wrong",next,next));
		assertThrows(IllegalArgumentException.class, () -> store.changePassword(auth,old,next,old));
		assertThrows(IllegalArgumentException.class, () -> store.changePassword(auth,old,old,old));
		assertThrows(IllegalArgumentException.class, () -> store.changePassword(auth,old,"short","short"));
		verify(store,never()).save(anyString(),anyString(),anyLong(),anyString());
		doNothing().when(store).save("member",next,2L,"");
		store.changePassword(auth,old,next,next);
		verify(store).save("member",next,2L,"");
		doReturn(3L).when(store).version("member");
		assertThrows(IllegalArgumentException.class, () -> store.changePassword(auth,old,next,next));
	}

	@Test
	void renewsOnlyCurrentSessionWithoutKeepingCredentials() {
		var accounts = mock(AccountStore.class);
		var user = User.withUsername("member").password("hash").authorities("USER","VERSION_3").build();
		var auth = UsernamePasswordAuthenticationToken.authenticated("member",null,java.util.List.of());
		when(accounts.changePassword(eq(auth),anyString(),anyString(),anyString())).thenReturn(user);
		var req = new MockHttpServletRequest();
		String old = req.getSession().getId();
		var controller = new ProfileController(null,null,accounts,new AttemptLimits());
		try {
			controller.password(auth,"current","next","next",req,new MockHttpServletResponse());
			assertNotEquals(old,req.getSession().getId());
			var context = SecurityContextHolder.getContext();
			assertSame(context,req.getSession().getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
			assertTrue(context.getAuthentication().getAuthorities().contains(new org.springframework.security.core.authority.SimpleGrantedAuthority("VERSION_3")));
			assertNull(user.getPassword());
		} finally {
			SecurityContextHolder.clearContext();
		}
	}
}

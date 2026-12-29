package de.webalf.slotbot.service.api;

import de.webalf.slotbot.exception.BusinessRuntimeException;
import de.webalf.slotbot.exception.ResourceNotFoundException;
import de.webalf.slotbot.model.Event;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.authentication.ApiTokenType;
import de.webalf.slotbot.service.EventService;
import de.webalf.slotbot.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.stream.Stream;

import static de.webalf.slotbot.AssertionUtils.assertMessageEquals;
import static de.webalf.slotbot.util.permissions.PermissionHelper.buildGuildAuthenticationWithPrefix;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * @author Alf
 * @since 28.12.2026
 */
@ExtendWith(MockitoExtension.class)
class EventApiServiceTest {
	private static final long EVENT_ID = 1;
	private static final long GUILD_ID = 2;
	private static final int SLOT_NUMBER = 3;
	private static final long USER_ID = 12345;
	private static final String INVALID_USER_ID_MESSAGE = "Invalid user id";

	@Mock
	private EventService eventService;
	@Mock
	private MessageSource messageSource;
	@Mock
	private UserService userService;

	@InjectMocks
	private EventApiService sut;

	private Event event;

	@BeforeEach
	void setUp() {
		final Guild ownerGuild = Guild.builder().id(GUILD_ID).build();
		event = Event.builder().id(EVENT_ID).ownerGuild(ownerGuild).build();
		when(eventService.findById(EVENT_ID)).thenReturn(event);
		SecurityContextHolder.getContext().setAuthentication(
				new TestingAuthenticationToken("token", null, buildGuildAuthenticationWithPrefix(ApiTokenType.WRITE.name(), GUILD_ID)));
	}

	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void slotSlotsUserFoundByUserId() {
		final User user = User.builder().id(USER_ID).discordId(123456789012345678L).build();
		when(userService.findExisting(USER_ID)).thenReturn(user);
		when(eventService.slot(event, SLOT_NUMBER, user)).thenReturn(event);

		assertSame(event, sut.slot(EVENT_ID, SLOT_NUMBER, Long.toString(USER_ID)));
	}

	@Test
	void slotThrowsForUnknownUser() {
		when(userService.findExisting(USER_ID)).thenThrow(new ResourceNotFoundException());
		final String userId = Long.toString(USER_ID);

		assertThrows(ResourceNotFoundException.class, () -> sut.slot(EVENT_ID, SLOT_NUMBER, userId));
		verify(eventService, never()).slot(any(Event.class), anyInt(), any(User.class));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void slotRejectsInvalidUserId(String name, String userId) {
		when(messageSource.getMessage("api.userId.error", null, event.getOwnerGuildLocale())).thenReturn(INVALID_USER_ID_MESSAGE);

		final BusinessRuntimeException exception = assertThrows(BusinessRuntimeException.class, () -> sut.slot(EVENT_ID, SLOT_NUMBER, userId));
		assertMessageEquals(INVALID_USER_ID_MESSAGE, exception);
		verifyNoInteractions(userService);
		verify(eventService, never()).slot(any(Event.class), anyInt(), any(User.class));
	}

	private static Stream<Arguments> slotRejectsInvalidUserId() {
		return Stream.of(
				Arguments.of("Text", "user"),
				Arguments.of("Mention", "<@123456789012345678>"),
				Arguments.of("Number with text", "12345a"),
				Arguments.of("Decimal", "123.45"),
				Arguments.of("Whitespace", " "),
				Arguments.of("Too large", "9223372036854775808"),
				Arguments.of("Default user", Long.toString(User.DEFAULT_USER_ID))
		);
	}
}

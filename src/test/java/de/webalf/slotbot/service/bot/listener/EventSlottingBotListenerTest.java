package de.webalf.slotbot.service.bot.listener;

import de.webalf.slotbot.feature.swap.SwapRequestService;
import de.webalf.slotbot.feature.swap.event.SwapRequestAcceptedEvent;
import de.webalf.slotbot.feature.swap.event.SwapRequestCreatedEvent;
import de.webalf.slotbot.feature.swap.event.SwapRequestDeclinedEvent;
import de.webalf.slotbot.model.Event;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.Slot;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.enums.Language;
import de.webalf.slotbot.util.bot.DirectMessageHelper;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;

/**
 * @author Alf
 * @since 29.12.2026
 */
@ExtendWith(MockitoExtension.class)
class EventSlottingBotListenerTest {
	private static final long SWAP_REQUEST_ID = 1;
	private static final long MESSAGE_ID = 2;
	private static final long REQUESTER_ID = 12345;
	private static final long REQUESTER_DISCORD_ID = 123456789012345678L;
	private static final long FOREIGN_ID = 12346;
	private static final long FOREIGN_DISCORD_ID = 223456789012345678L;
	private static final String REQUESTER_MENTION = "<@" + REQUESTER_DISCORD_ID + ">";
	private static final String FOREIGN_MENTION = "<@" + FOREIGN_DISCORD_ID + ">";
	private static final Language LANGUAGE = Language.EN;
	private static final Locale LOCALE = LANGUAGE.getRegionalLocale();

	@Mock
	private DirectMessageHelper directMessageHelper;
	@Mock
	private MessageSource messageSource;
	@Mock
	private SwapRequestService swapRequestService;
	@Mock
	private ApplicationEventPublisher eventPublisher;

	@Captor
	private ArgumentCaptor<Consumer<Message>> successCaptor;
	@Captor
	private ArgumentCaptor<Consumer<? super Throwable>> failureCaptor;

	@InjectMocks
	private EventSlottingBotListener sut;

	//swapRequestCreated
	@Test
	void swapRequestCreatedSendsRequestToForeignDiscordUser() {
		mockSwapRequestMessages();

		sut.swapRequestCreated(buildSwapRequest(REQUESTER_DISCORD_ID, FOREIGN_DISCORD_ID));

		verifyRequestSent();
		verifyNoMoreInteractions(directMessageHelper);
		verifyNoInteractions(eventPublisher);
	}

	@Test
	void swapRequestCreatedStoresMessageIdOfSentRequest() {
		mockSwapRequestMessages();
		final Message message = mock(Message.class);
		when(message.getIdLong()).thenReturn(MESSAGE_ID);

		sut.swapRequestCreated(buildSwapRequest(REQUESTER_DISCORD_ID, FOREIGN_DISCORD_ID));
		verifyRequestSent();
		successCaptor.getValue().accept(message);

		verify(swapRequestService).addMessageId(SWAP_REQUEST_ID, MESSAGE_ID);
		verifyNoInteractions(eventPublisher);
	}

	@Test
	void swapRequestCreatedDeclinesRequestThatCanNotBeSent() {
		mockSwapRequestMessages();
		when(messageSource.getMessage("event.swapRequest.error", new String[]{FOREIGN_MENTION}, LOCALE)).thenReturn("Error");

		sut.swapRequestCreated(buildSwapRequest(REQUESTER_DISCORD_ID, FOREIGN_DISCORD_ID));
		verifyRequestSent();
		failureCaptor.getValue().accept(new RuntimeException());

		verify(directMessageHelper).sendDmToRecipient(REQUESTER_DISCORD_ID, "Error");
		verify(eventPublisher).publishEvent(buildDeclinedEvent(REQUESTER_DISCORD_ID, FOREIGN_DISCORD_ID));
		verifyNoInteractions(swapRequestService);
	}

	@Test
	void swapRequestCreatedDeclinesRequestToUserWithoutDiscordId() {
		when(messageSource.getMessage("event.swapRequest.unreachable", new String[]{"2", "Foreign slot", "Event"}, LOCALE)).thenReturn("Unreachable");

		final SwapRequestCreatedEvent swapRequest = buildSwapRequest(REQUESTER_DISCORD_ID, null);

		sut.swapRequestCreated(swapRequest);

		verify(directMessageHelper).sendDmToRecipient(swapRequest.requester(), "Unreachable");
		verifyNoMoreInteractions(directMessageHelper);
		verify(eventPublisher).publishEvent(buildDeclinedEvent(REQUESTER_DISCORD_ID, null));
	}

	@Test
	void swapRequestCreatedDeclinesRequestFromUserWithoutDiscordId() {
		when(messageSource.getMessage("event.swapRequest.unreachable", new String[]{"2", "Foreign slot", "Event"}, LOCALE)).thenReturn("Unreachable");
		final SwapRequestCreatedEvent swapRequest = buildSwapRequest(null, FOREIGN_DISCORD_ID);

		sut.swapRequestCreated(swapRequest);

		verify(directMessageHelper).sendDmToRecipient(swapRequest.requester(), "Unreachable"); //Skipped by the helper
		verifyNoMoreInteractions(directMessageHelper);
		verify(eventPublisher).publishEvent(buildDeclinedEvent(null, FOREIGN_DISCORD_ID));
	}

	//swapRequestAccepted
	@Test
	void swapRequestAcceptedDeletesRequestOfForeignDiscordUser() {
		sut.swapRequestAccepted(new SwapRequestAcceptedEvent(FOREIGN_DISCORD_ID, MESSAGE_ID));

		verify(directMessageHelper).deleteDmOfRecipient(FOREIGN_DISCORD_ID, MESSAGE_ID);
	}

	@Test
	void swapRequestAcceptedSkipsUserWithoutDiscordId() {
		sut.swapRequestAccepted(new SwapRequestAcceptedEvent(null, MESSAGE_ID));

		verifyNoInteractions(directMessageHelper);
	}

	//swapRequestDeclined
	@Test
	void swapRequestDeclinedInformsBothDiscordUsers() {
		when(messageSource.getMessage("bot.button.swap.declined.decliner", new String[]{REQUESTER_MENTION}, LOCALE)).thenReturn("Decliner");
		when(messageSource.getMessage("bot.button.swap.declined.requester", new String[]{FOREIGN_MENTION}, LOCALE)).thenReturn("Requester");

		sut.swapRequestDeclined(new SwapRequestDeclinedEvent(SWAP_REQUEST_ID, REQUESTER_DISCORD_ID, FOREIGN_DISCORD_ID, MESSAGE_ID, LOCALE));

		verify(directMessageHelper).editDmOfRecipientAndRemoveComponents(FOREIGN_DISCORD_ID, MESSAGE_ID, "Decliner");
		verify(directMessageHelper).sendDmToRecipient(REQUESTER_DISCORD_ID, "Requester");
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void swapRequestDeclinedSkipsIncompleteRequest(String name, SwapRequestDeclinedEvent declinedEvent) {
		sut.swapRequestDeclined(declinedEvent);

		verifyNoInteractions(directMessageHelper);
	}

	private static Stream<Arguments> swapRequestDeclinedSkipsIncompleteRequest() {
		return Stream.of(
				Arguments.of("Request not sent", new SwapRequestDeclinedEvent(SWAP_REQUEST_ID, REQUESTER_DISCORD_ID, FOREIGN_DISCORD_ID, null, LOCALE)),
				Arguments.of("Requester without discord id", new SwapRequestDeclinedEvent(SWAP_REQUEST_ID, null, FOREIGN_DISCORD_ID, MESSAGE_ID, LOCALE)),
				Arguments.of("Foreign without discord id", new SwapRequestDeclinedEvent(SWAP_REQUEST_ID, REQUESTER_DISCORD_ID, null, MESSAGE_ID, LOCALE))
		);
	}

	/**
	 * Verifies that the swap request was sent to the foreign user and captures its callbacks
	 */
	private void verifyRequestSent() {
		verify(directMessageHelper).sendDmToRecipient(eq(FOREIGN_DISCORD_ID), eq("Request"), successCaptor.capture(), failureCaptor.capture(), any(), any());
	}

	private void mockSwapRequestMessages() {
		when(messageSource.getMessage("event.swapRequest", new String[]{REQUESTER_MENTION, "1", "Requester slot", "Event", "2", "Foreign slot"}, LOCALE)).thenReturn("Request");
		when(messageSource.getMessage("accept", null, LOCALE)).thenReturn("Accept");
		when(messageSource.getMessage("decline", null, LOCALE)).thenReturn("Decline");
	}

	private static SwapRequestCreatedEvent buildSwapRequest(Long requesterDiscordId, Long foreignDiscordId) {
		return SwapRequestCreatedEvent.builder()
				.swapRequestId(SWAP_REQUEST_ID)
				.requester(User.builder().id(REQUESTER_ID).discordId(requesterDiscordId).build())
				.requesterSlot(Slot.builder().number(1).name("Requester slot").build())
				.event(Event.builder().name("Event").ownerGuild(Guild.builder().id(1).language(LANGUAGE).build()).build())
				.foreign(User.builder().id(FOREIGN_ID).discordId(foreignDiscordId).build())
				.foreignSlot(Slot.builder().number(2).name("Foreign slot").build())
				.build();
	}

	private static SwapRequestDeclinedEvent buildDeclinedEvent(Long requesterDiscordId, Long foreignDiscordId) {
		return SwapRequestDeclinedEvent.builder()
				.swapRequestId(SWAP_REQUEST_ID)
				.requesterDiscordUserId(requesterDiscordId)
				.foreignDiscordUserId(foreignDiscordId)
				.locale(LOCALE)
				.build();
	}
}

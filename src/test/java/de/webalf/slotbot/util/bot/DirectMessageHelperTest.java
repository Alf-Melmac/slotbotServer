package de.webalf.slotbot.util.bot;

import de.webalf.slotbot.model.User;
import de.webalf.slotbot.service.bot.BotService;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.function.Consumer;

import static org.mockito.Mockito.*;

/**
 * @author Alf
 * @since 28.12.2026
 */
@ExtendWith(MockitoExtension.class)
class DirectMessageHelperTest {
	private static final long USER_ID = 12345;
	private static final long DISCORD_ID = 123456789012345678L;

	@Mock
	private BotService botService;
	@Mock
	private JDA jda;
	@Mock
	private SelfUser selfUser;
	@Mock
	private CacheRestAction<PrivateChannel> openPrivateChannelAction;
	@Mock
	private RestAction<Object> channelAction;

	@InjectMocks
	private DirectMessageHelper sut;

	@Test
	void sendDmToRecipientOpensPrivateChannelByDiscordId() {
		mockPrivateChannelOpening();

		sut.sendDmToRecipient(User.builder().id(USER_ID).discordId(DISCORD_ID).build(), "Message");

		verify(channelAction).queue(isNull(), notNull());
	}

	@Test
	void sendDmToRecipientPassesFailureToPrivateChannelAction() {
		mockPrivateChannelOpening();
		final Consumer<Throwable> failure = _ -> {};

		sut.sendDmToRecipient(DISCORD_ID, "Message", null, failure);

		verify(channelAction).queue(isNull(), same(failure));
	}

	@Test
	void sendDmToRecipientSkipsUserWithoutDiscordId() {
		sut.sendDmToRecipient(User.builder().id(USER_ID).build(), "Message");

		verifyNoInteractions(botService);
	}

	private void mockPrivateChannelOpening() {
		when(botService.getJda()).thenReturn(jda);
		when(jda.getSelfUser()).thenReturn(selfUser);
		when(selfUser.getId()).thenReturn("1");
		when(jda.openPrivateChannelById(DISCORD_ID)).thenReturn(openPrivateChannelAction);
		doReturn(channelAction).when(openPrivateChannelAction).flatMap(any());
	}
}

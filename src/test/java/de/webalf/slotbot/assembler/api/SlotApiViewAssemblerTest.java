package de.webalf.slotbot.assembler.api;

import de.webalf.slotbot.assembler.website.DiscordUserAssembler;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.dtos.website.UserNameDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * @author Alf
 * @since 28.12.2026
 */
@ExtendWith(MockitoExtension.class)
class SlotApiViewAssemblerTest {
	private static final long USER_ID = 12345;

	@Mock
	private DiscordUserAssembler discordUserAssembler;

	@InjectMocks
	private SlotApiViewAssembler sut;

	@Test
	void toUserNameDtoUsesNameInGuild() {
		final User user = User.builder().id(USER_ID).build();
		final Guild guild = Guild.builder().id(1).build();
		when(discordUserAssembler.getName(user, guild)).thenReturn("Name");

		final UserNameDto dto = sut.toUserNameDto(user, guild);

		assertThat(dto)
				.extracting(UserNameDto::getId, UserNameDto::getName)
				.containsExactly(Long.toString(USER_ID), "Name");
	}

	@Test
	void toUserNameDtoIgnoresDefaultUser() {
		final User defaultUser = User.builder().id(User.DEFAULT_USER_ID).build();

		assertNull(sut.toUserNameDto(defaultUser, Guild.builder().id(1).build()));
		verifyNoInteractions(discordUserAssembler);
	}
}

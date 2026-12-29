package de.webalf.slotbot.assembler.website;

import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.dtos.website.DiscordUserDto;
import de.webalf.slotbot.model.external.discord.DiscordGuildMember;
import de.webalf.slotbot.model.external.discord.DiscordUser;
import de.webalf.slotbot.service.external.DiscordBotService;
import de.webalf.slotbot.util.bot.DiscordUserUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

/**
 * @author Alf
 * @since 28.12.2026
 */
@ExtendWith(MockitoExtension.class)
class DiscordUserAssemblerTest {
	private static final long USER_ID = 12345;
	private static final long DISCORD_ID = 706254758721224707L; // Default avatar differs from the one of USER_ID
	private static final long GUILD_DISCORD_ID = 876543210987654321L;
	private static final User USER = User.builder().id(USER_ID).discordId(DISCORD_ID).build();
	private static final Guild GUILD = Guild.builder().id(1).discordId(GUILD_DISCORD_ID).build();
	private static final DiscordUser DISCORD_USER = DiscordUser.builder().id(DISCORD_ID).username("user").global_name("User").build();

	@Mock
	private DiscordBotService discordBotService;

	@InjectMocks
	private DiscordUserAssembler sut;

	@Test
	void toDtoWithDiscordUserUsesUserId() {
		when(discordBotService.getUser(DISCORD_ID)).thenReturn(DISCORD_USER);

		assertIdAndName(sut.toDto(USER), "User");
	}

	@Test
	void toDtoWithGuildMemberUsesUserId() {
		when(discordBotService.getGuildMember(DISCORD_ID, GUILD_DISCORD_ID)).thenReturn(DiscordGuildMember.builder().user(DISCORD_USER).nick("Nick").build());

		assertIdAndName(sut.toDto(USER, GUILD), "Nick");
	}

	@Test
	void toDtoNamesUnresolvableUserByDiscordId() {
		assertUnresolvable(sut.toDto(USER));
	}

	@Test
	void toDtoNamesUnresolvableGuildMemberByDiscordId() {
		assertUnresolvable(sut.toDto(USER, GUILD));
	}

	@Test
	void toDtoNamesUserWithoutDiscordIdById() {
		final DiscordUserDto dto = sut.toDto(User.builder().id(USER_ID).build());

		assertIdAndName(dto, Long.toString(USER_ID));
		assertNull(dto.getAvatarUrl());
	}

	@Test
	void getNameResolvesNameByDiscordId() {
		when(discordBotService.getName(DISCORD_ID, GUILD_DISCORD_ID)).thenReturn("Name");

		assertEquals("Name", sut.getName(USER, GUILD));
	}

	private static void assertUnresolvable(DiscordUserDto dto) {
		assertIdAndName(dto, Long.toString(DISCORD_ID));
		assertThat(dto.getAvatarUrl())
				.isEqualTo(DiscordUserUtils.getAvatarUrl(DISCORD_ID, null))
				.isNotEqualTo(DiscordUserUtils.getAvatarUrl(USER_ID, null));
	}

	private static void assertIdAndName(DiscordUserDto dto, String name) {
		assertThat(dto)
				.extracting(DiscordUserDto::getId, DiscordUserDto::getName)
				.containsExactly(Long.toString(USER_ID), name);
	}
}

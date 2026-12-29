package de.webalf.slotbot.service.bot.listener;

import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.event.GuildUserCreatedEvent;
import de.webalf.slotbot.model.event.GuildUserDeleteEvent;
import de.webalf.slotbot.model.event.GuildUserRoleUpdateEvent;
import de.webalf.slotbot.service.GuildService;
import de.webalf.slotbot.service.UserService;
import de.webalf.slotbot.service.integration.GuildDiscordService;
import de.webalf.slotbot.util.permissions.Role;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Set;

import static org.mockito.Mockito.*;

/**
 * @author Alf
 * @since 28.12.2026
 */
@ExtendWith(MockitoExtension.class)
class GuildUserBotListenerTest {
	private static final long GUILD_ID = 1;
	private static final long DISCORD_GUILD_ID = 876543210987654321L;
	private static final long USER_ID = 12345;
	private static final long DISCORD_USER_ID = 123456789012345678L;
	private static final long DISCORD_ADMIN_ROLE_ID = 111111111111111111L;

	@Mock
	private GuildService guildService;
	@Mock
	private UserService userService;
	@Mock
	private GuildDiscordService guildDiscordService;
	@Mock
	private net.dv8tion.jda.api.entities.Guild discordGuild;
	@Mock
	private net.dv8tion.jda.api.entities.Role discordAdminRole;
	@Mock
	private Member member;
	@Mock
	private AuditableRestAction<Void> roleAction;

	@InjectMocks
	private GuildUserBotListener sut;

	//onGuildUserCreatedEvent
	@Test
	void onGuildUserCreatedEventAddsRoleToDiscordUser() {
		guildWithAdminRole();
		userWithDiscordId();
		discordGuildWithAdminRoleAndMember();
		when(discordGuild.addRoleToMember(member, discordAdminRole)).thenReturn(roleAction);

		sut.onGuildUserCreatedEvent(new GuildUserCreatedEvent(GUILD_ID, USER_ID, Role.ADMINISTRATOR));

		verify(roleAction).queue();
		verify(discordGuild, never()).getMemberById(USER_ID);
	}

	@Test
	void onGuildUserCreatedEventSkipsUserWithoutDiscordId() {
		guildWithAdminRole();
		userWithoutDiscordId();

		sut.onGuildUserCreatedEvent(new GuildUserCreatedEvent(GUILD_ID, USER_ID, Role.ADMINISTRATOR));

		verifyNoInteractions(guildDiscordService);
	}

	//onGuildUserRoleUpdateEvent
	@Test
	void onGuildUserRoleUpdateEventModifiesRolesOfDiscordUser() {
		guildWithAdminRole();
		userWithDiscordId();
		discordGuildWithAdminRoleAndMember();
		when(guildDiscordService.isAllowedToManageRoles(discordGuild)).thenReturn(true);
		when(discordGuild.modifyMemberRoles(member, Set.of(discordAdminRole), Collections.emptySet())).thenReturn(roleAction);

		sut.onGuildUserRoleUpdateEvent(new GuildUserRoleUpdateEvent(GUILD_ID, USER_ID, null, Role.ADMINISTRATOR));

		verify(roleAction).queue();
		verify(discordGuild, never()).getMemberById(USER_ID);
	}

	@Test
	void onGuildUserRoleUpdateEventSkipsUserWithoutDiscordId() {
		guildWithAdminRole();
		userWithoutDiscordId();

		sut.onGuildUserRoleUpdateEvent(new GuildUserRoleUpdateEvent(GUILD_ID, USER_ID, null, Role.ADMINISTRATOR));

		verifyNoInteractions(guildDiscordService);
	}

	//onGuildUserDeleteEvent
	@Test
	void onGuildUserDeleteEventRemovesRoleFromDiscordUser() {
		guildWithAdminRole();
		userWithDiscordId();
		discordGuildWithAdminRoleAndMember();
		when(discordGuild.removeRoleFromMember(member, discordAdminRole)).thenReturn(roleAction);

		sut.onGuildUserDeleteEvent(new GuildUserDeleteEvent(GUILD_ID, USER_ID, Role.ADMINISTRATOR));

		verify(roleAction).queue();
		verify(discordGuild, never()).getMemberById(USER_ID);
	}

	@Test
	void onGuildUserDeleteEventSkipsUserWithoutDiscordId() {
		guildWithAdminRole();
		userWithoutDiscordId();

		sut.onGuildUserDeleteEvent(new GuildUserDeleteEvent(GUILD_ID, USER_ID, Role.ADMINISTRATOR));

		verifyNoInteractions(guildDiscordService);
	}

	private void guildWithAdminRole() {
		when(guildService.findExisting(GUILD_ID)).thenReturn(Guild.builder().id(GUILD_ID).discordId(DISCORD_GUILD_ID).adminRole(DISCORD_ADMIN_ROLE_ID).build());
	}

	private void userWithDiscordId() {
		when(userService.findExisting(USER_ID)).thenReturn(User.builder().id(USER_ID).discordId(DISCORD_USER_ID).build());
	}

	private void userWithoutDiscordId() {
		when(userService.findExisting(USER_ID)).thenReturn(User.builder().id(USER_ID).build());
	}

	private void discordGuildWithAdminRoleAndMember() {
		when(guildDiscordService.getGuildById(DISCORD_GUILD_ID)).thenReturn(discordGuild);
		when(discordGuild.getRoleById(DISCORD_ADMIN_ROLE_ID)).thenReturn(discordAdminRole);
		when(discordGuild.getMemberById(DISCORD_USER_ID)).thenReturn(member);
	}
}

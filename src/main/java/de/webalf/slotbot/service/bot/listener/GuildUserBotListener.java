package de.webalf.slotbot.service.bot.listener;

import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.event.GuildUserCreatedEvent;
import de.webalf.slotbot.model.event.GuildUserDeleteEvent;
import de.webalf.slotbot.model.event.GuildUserRoleUpdateEvent;
import de.webalf.slotbot.service.GuildService;
import de.webalf.slotbot.service.UserService;
import de.webalf.slotbot.service.integration.GuildDiscordService;
import de.webalf.slotbot.util.bot.DiscordRoleUtils;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

/**
 * @author Alf
 * @since 03.10.2023
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GuildUserBotListener {
	private final GuildService guildService;
	private final UserService userService;
	private final GuildDiscordService guildDiscordService;

	@EventListener
	@Async
	public void onGuildUserCreatedEvent(@NonNull GuildUserCreatedEvent event) {
		final long guildId = event.guildId();
		final DiscordMemberRole memberRole = findDiscordMemberRole(guildId, event.userId(), event.role());
		if (memberRole == null) {
			return;
		}
		final net.dv8tion.jda.api.entities.Guild discordGuild = memberRole.discordGuild();
		log.trace("Trying to add role {} to user {} in guild {}", memberRole.discordRoleId(), event.userId(), guildId);
		final Role discordRole = DiscordRoleUtils.getRoleById(discordGuild, memberRole.discordRoleId());
		log.trace("Adding role {} to user {} in guild {}", discordRole, event.userId(), guildId);
		discordGuild.addRoleToMember(getMemberById(discordGuild, memberRole.discordUserId()), discordRole).queue();
	}

	@EventListener
	@Async
	public void onGuildUserRoleUpdateEvent(@NonNull GuildUserRoleUpdateEvent event) {
		final long guildId = event.guildId();
		final Guild guild = guildService.findExisting(guildId);

		final Long discordGuildId = guild.getDiscordId();
		if (discordGuildId == null) {
			return;
		}
		final Long oldDiscordRoleId = guild.getDiscordRole(event.oldRole());
		final Long newDiscordRoleId = guild.getDiscordRole(event.newRole());
		if (Objects.equals(oldDiscordRoleId, newDiscordRoleId)) {
			return;
		}
		final Long discordUserId = findDiscordUserId(event.userId());
		if (discordUserId == null) {
			return;
		}
		final net.dv8tion.jda.api.entities.Guild discordGuild = guildDiscordService.getGuildById(discordGuildId);
		if (!guildDiscordService.isAllowedToManageRoles(discordGuild)) {
			log.debug("Bot is not allowed to manage roles in guild {}", guildId);
			return;
		}
		final Role oldDiscordRole = DiscordRoleUtils.getRoleById(discordGuild, oldDiscordRoleId);
		final Role newDiscordRole = DiscordRoleUtils.getRoleById(discordGuild, newDiscordRoleId);
		log.trace("Updating roles for user {} in guild {}. Old role {}, new role {}", event.userId(), guildId, oldDiscordRole, newDiscordRole);
		discordGuild.modifyMemberRoles(
						getMemberById(discordGuild, discordUserId),
						newDiscordRole != null ? Set.of(newDiscordRole) : Collections.emptySet(),
						oldDiscordRole != null ? Set.of(oldDiscordRole) : Collections.emptySet())
				.queue();
	}

	@EventListener
	@Async
	public void onGuildUserDeleteEvent(@NonNull GuildUserDeleteEvent event) {
		final long guildId = event.guildId();
		final DiscordMemberRole memberRole = findDiscordMemberRole(guildId, event.userId(), event.role());
		if (memberRole == null) {
			return;
		}
		final net.dv8tion.jda.api.entities.Guild discordGuild = memberRole.discordGuild();
		final Member member = discordGuild.getMemberById(memberRole.discordUserId());
		if (member == null) {
			log.trace("User {} is no longer a member of guild {}, no role to remove", event.userId(), guildId);
			return;
		}
		final Role discordRole = DiscordRoleUtils.getRoleById(discordGuild, memberRole.discordRoleId());
		log.trace("Removing role {} from user {} in guild {}", discordRole, event.userId(), guildId);
		discordGuild.removeRoleFromMember(member, discordRole).queue();
	}

	private record DiscordMemberRole(net.dv8tion.jda.api.entities.Guild discordGuild, long discordRoleId, long discordUserId) {}

	/**
	 * Finds the discord guild, the discord role configured for the given role and the discord id of the given user
	 *
	 * @param guildId guild to look up
	 * @param userId  user to look up
	 * @param role    to find discord role for
	 * @return discord member role, or {@code null} if the guild has no discord guild, no discord role is configured or
	 * the user isn't linked to a discord user
	 */
	private DiscordMemberRole findDiscordMemberRole(long guildId, long userId, de.webalf.slotbot.util.permissions.Role role) {
		final Guild guild = guildService.findExisting(guildId);

		final Long discordGuildId = guild.getDiscordId();
		if (discordGuildId == null) {
			return null;
		}
		final Long discordRoleId = guild.getDiscordRole(role);
		if (discordRoleId == null) {
			return null;
		}
		final Long discordUserId = findDiscordUserId(userId);
		if (discordUserId == null) {
			return null;
		}
		return new DiscordMemberRole(guildDiscordService.getGuildById(discordGuildId), discordRoleId, discordUserId);
	}

	/**
	 * Finds the discord id of the given user
	 *
	 * @param userId user to look up
	 * @return discord id, or {@code null} if the user isn't linked to a discord user
	 */
	private Long findDiscordUserId(long userId) {
		return userService.findExisting(userId).getDiscordId();
	}

	private Member getMemberById(@NonNull net.dv8tion.jda.api.entities.Guild discordGuild, long discordUserId) {
		final Member member = discordGuild.getMemberById(discordUserId);
		if (member == null) {
			throw new IllegalStateException("Member " + discordUserId + " couldn't be found.");
		}
		return member;
	}
}

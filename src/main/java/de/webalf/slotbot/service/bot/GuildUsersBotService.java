package de.webalf.slotbot.service.bot;

import de.webalf.slotbot.service.GuildUsersService;
import de.webalf.slotbot.service.SchedulerService;
import de.webalf.slotbot.util.bot.DiscordRoleUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.entities.Role;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

import static java.util.concurrent.TimeUnit.SECONDS;

/**
 * Wrapper for {@link GuildUsersService} to be used by discord bot
 *
 * @author Alf
 * @since 28.01.2023
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GuildUsersBotService {
	private final GuildUsersService guildUsersService;
	private final GuildBotService guildBotService;
	private final UserBotService userBotService;
	private final SchedulerService schedulerService;

	private static final Map<GuildMember, RoleChange> SCHEDULED_ROLE_CHANGE = new ConcurrentHashMap<>();

	private record GuildMember(long discordGuildId, long discordUserId) {}

	private record RoleChange(Future<?> future, Set<Long> memberRoles) {}

	public void add(long discordGuildId, long discordUserId) {
		guildUsersService.add(guildBotService.find(discordGuildId), userBotService.findOrCreate(discordUserId), null);
	}

	public void remove(long discordGuildId, long discordUserId) {
		guildUsersService.removeOptional(discordGuildId, discordUserId);
	}

	@Async
	public void memberRolesAdd(long discordGuildId, long discordUserId, List<Role> addedDiscordRoles, Set<Role> memberRoles) {
		scheduleRoleChange(discordGuildId, discordUserId, addedDiscordRoles, memberRoles);
	}

	@Async
	public void memberRolesRemove(long discordGuildId, long discordUserId, List<Role> removedDiscordRoles, Set<Role> memberRoles) {
		scheduleRoleChange(discordGuildId, discordUserId, removedDiscordRoles, memberRoles);
	}

	private void scheduleRoleChange(long discordGuildId, long discordUserId, List<Role> changedDiscordRoles, Set<Role> memberRoles) {
		final Set<Long> changedRoleIds = DiscordRoleUtils.getRoleIds(changedDiscordRoles);
		if (guildUsersService.noRoleConfiguredForGuild(discordGuildId, changedRoleIds)) {
			return;
		}

		final GuildMember guildMember = new GuildMember(discordGuildId, discordUserId);
		final RoleChange roleChange = SCHEDULED_ROLE_CHANGE.get(guildMember);
		if (roleChange != null) {
			final Future<?> future = roleChange.future();
			if (future != null && !future.isDone()) {
				log.trace("Cancel scheduled role change for guild {} member {}", guildMember.discordGuildId(), guildMember.discordUserId());
				future.cancel(false);
			}
		}
		final Set<Long> memberRoleIds = DiscordRoleUtils.getRoleIds(memberRoles);
		SCHEDULED_ROLE_CHANGE.put(guildMember, new RoleChange(schedulerService.schedule(
				() -> guildUsersService.onRolesChanged(guildBotService.find(discordGuildId), userBotService.findOrCreate(discordUserId), memberRoleIds),
				() -> SCHEDULED_ROLE_CHANGE.remove(guildMember),
				2, SECONDS),
				memberRoleIds));
	}
}

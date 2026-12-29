package de.webalf.slotbot.service;

import de.webalf.slotbot.exception.BusinessRuntimeException;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.GuildUser;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.event.BanEvent;
import de.webalf.slotbot.model.event.GuildUserCreatedEvent;
import de.webalf.slotbot.model.event.GuildUserDeleteEvent;
import de.webalf.slotbot.repository.GlobalRoleRepository;
import de.webalf.slotbot.repository.GuildUsersRepository;
import de.webalf.slotbot.util.permissions.Role;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static de.webalf.slotbot.util.permissions.PermissionHelper.buildAuthenticationWithPrefix;
import static de.webalf.slotbot.util.permissions.PermissionHelper.buildGuildAuthenticationWithPrefix;

/**
 * @author Alf
 * @since 18.01.2023
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class GuildUsersService {
	private final GuildUsersRepository guildUsersRepository;
	private final UserService userService;
	private final GuildService guildService;
	private final GlobalRoleRepository globalRoleRepository;
	private final ApplicationEventPublisher eventPublisher;
	private final BanService banService;

	public Page<GuildUser> findGuildUsers(@NonNull Guild guild, Pageable pageable) {
		return guildUsersRepository.findByGuild(guild, pageable);
	}

	public Set<GuildUser> findByUserId(long userId) {
		return guildUsersRepository.findByIdUserId(userId);
	}

	/**
	 * Finds the discord ids of all users with admin role in the given guild
	 *
	 * @param guild to find admins in
	 * @return discord user ids with admin role. Admins without a discord id are not included
	 */
	public Set<Long> findAdminDiscordUserIds(@NonNull Guild guild) {
		return guildUsersRepository.findDiscordUserIdsByGuildAndRole(guild, Role.ADMINISTRATOR);
	}

	public GuildUser add(@NonNull Guild guild, @NonNull User user, Role role) {
		if (banService.isBanned(user, guild)) {
			throw BusinessRuntimeException.builder()
					.title("Um dieses Mitglied der Community hinzufügen zu können, muss erst der Ban aufgehoben werden.")
					.build();
		}

		log.trace("Adding user {} to guild {} with role {}", user.getId(), guild.getId(), role);
		return guildUsersRepository.findByGuildAndUser(guild, user)
				.orElseGet(() -> create(guild, user, role));
	}

	/**
	 * Creates a new guild with the logged-in user as its administrator
	 *
	 * @param groupIdentifier of the new guild
	 * @return created guild
	 * @see GuildService#create(String)
	 */
	public Guild createGuildWithAdmin(@NonNull String groupIdentifier) {
		final Guild guild = guildService.create(groupIdentifier);
		add(guild, userService.getLoggedIn(), Role.ADMINISTRATOR);
		return guild;
	}

	private GuildUser create(@NonNull Guild guild, @NonNull User user, Role role) {
		final GuildUser guildUser = guildUsersRepository.save(GuildUser.builder().user(user).guild(guild).role(role).build());
		eventPublisher.publishEvent(new GuildUserCreatedEvent(guildUser));
		return guildUser;
	}

	/**
	 * @see #remove(Guild, User)
	 */
	public void remove(long guildId, long userId) {
		final User user = userService.findExisting(userId);
		final Guild guild = guildService.findExisting(guildId);

		remove(guild, user);
	}

	private void remove(@NonNull Guild guild, @NonNull User user) {
		log.trace("Removing user {} from guild {}", user.getId(), guild.getId());
		guildUsersRepository.findByGuildAndUser(guild, user)
				.ifPresent(guildUser -> {
					eventPublisher.publishEvent(new GuildUserDeleteEvent(guildUser));
					guildUsersRepository.delete(guildUser);
				});
	}

	/**
	 * Removes the user from the guild, if the user is known and a member of it
	 *
	 * @param discordGuildId discord id of the guild
	 * @param discordUserId  discord id of the user
	 */
	@Async
	public void removeOptional(long discordGuildId, long discordUserId) {
		final Guild guild = guildService.findExistingByDiscordId(discordGuildId);
		guildUsersRepository.deleteById_GuildIdAndUser_DiscordId(guild.getId(), discordUserId)
				.forEach(guildUser -> eventPublisher.publishEvent(new GuildUserDeleteEvent(guildUser)));
	}

	/**
	 * Removes all users except the given ones from the given guild. Users without a discord id are not removed
	 *
	 * @param guild          to remove users from
	 * @param discordUserIds discord ids of the users to keep
	 * @param keepAdmins     if true, users with admin role will not be removed
	 */
	public void removeExcept(@NonNull Guild guild, Set<Long> discordUserIds, boolean keepAdmins) {
		final List<GuildUser> removed = keepAdmins
				? guildUsersRepository.deleteByGuildAndUser_DiscordIdNotNullAndUser_DiscordIdNotInAndRoleNot(guild, discordUserIds, Role.ADMINISTRATOR)
				: guildUsersRepository.deleteByGuildAndUser_DiscordIdNotNullAndUser_DiscordIdNotIn(guild, discordUserIds);
		removed.forEach(guildUser -> eventPublisher.publishEvent(new GuildUserDeleteEvent(guildUser)));
	}

	public void ban(long guildId, long userId, String reason) {
		banService.ban(userId, guildId, reason);
		remove(guildId, userId);
	}

	/**
	 * @see #setRole(Guild, User, Role)
	 */
	public void setRole(long guildId, long userId, Role role) {
		final Guild guild = guildService.findExisting(guildId);
		final User user = userService.findExisting(userId);
		setRole(guild, user, role);
	}

	/**
	 * Sets the given role for the given user in the given guild
	 *
	 * @param guild guild to set role for
	 * @param user  user with role
	 * @param role  to set
	 */
	private void setRole(@NonNull Guild guild, @NonNull User user, Role role) {
		log.trace("Setting role {} for user {} in guild {}", role, user.getId(), guild.getId());
		guildUsersRepository.findByGuildAndUser(guild, user)
				.ifPresentOrElse(guildUser -> guildUser.setRole(role),
						() -> create(guild, user, role));
	}

	/**
	 * Checks if one of the given roles is configured for any role in the given guild
	 *
	 * @return true if no role matches a configured role
	 */
	public boolean noRoleConfiguredForGuild(long discordGuildId, Set<Long> roles) {
		return !guildService.existsByDiscordIdAndAnyRoleIn(discordGuildId, roles);
	}

	/**
	 * Processes changes in the roles of the given user in the given guild.
	 *
	 * @param guild       guild the roles changed in
	 * @param user        user whose roles changed
	 * @param memberRoles new set of discord role ids of the user
	 */
	public void onRolesChanged(@NonNull Guild guild, @NonNull User user, Set<Long> memberRoles) {
		if (banService.isBanned(user, guild)) {
			log.trace("Skipping role change because user {} is banned in guild {}", user.getId(), guild.getId());
			return;
		}

		final Role newRole = evaluateRole(guild, memberRoles);
		//If a member role is configured and no role is left, remove user from guild
		if (guild.getMemberRole() != null && !memberRoles.contains(guild.getMemberRole()) && newRole == null) {
			remove(guild, user);
			return;
		}
		setRole(guild, user, newRole);
	}

	/**
	 * Evaluates which {@link Role} the user should have in the given guild based on the given member roles.
	 */
	private Role evaluateRole(@NonNull Guild guild, Set<Long> memberRoles) {
		if (guild.getAdminRole() != null && memberRoles.contains(guild.getAdminRole())) {
			return Role.ADMINISTRATOR;
		} else if (guild.getEventManageRole() != null && memberRoles.contains(guild.getEventManageRole())) {
			return Role.EVENT_MANAGE;
		}
		return null;
	}

	@EventListener
	@Async
	public void onBanEvent(@NonNull BanEvent event) {
		if (event.guildId() != null) return; // Only process global bans

		guildUsersRepository.deleteById_UserId(event.userId());
	}

	public Set<String> getApplicationRoles(long userId) {
		Set<String> roles = new HashSet<>();

		findByUserId(userId)
				.forEach(guildUser -> {
					final String role = guildUser.getApplicationRole();
					if (role == null) {
						return;
					}
					roles.add(buildAuthenticationWithPrefix(role)); //Add role for potential checks
					roles.add(buildGuildAuthenticationWithPrefix(role, guildUser.getId().getGuildId()));
				});

		globalRoleRepository.findAllByUserId(userId).stream()
				.map(globalRole -> buildAuthenticationWithPrefix(globalRole.getRole().getApplicationRole()))
				.forEach(roles::add);

		return roles;
	}
}

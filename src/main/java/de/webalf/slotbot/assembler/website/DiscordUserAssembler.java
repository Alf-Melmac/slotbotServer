package de.webalf.slotbot.assembler.website;

import de.webalf.slotbot.configuration.authentication.website.DiscordOAuthUser;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.dtos.website.DiscordUserDto;
import de.webalf.slotbot.model.external.discord.DiscordGuildMember;
import de.webalf.slotbot.model.external.discord.DiscordUser;
import de.webalf.slotbot.service.external.DiscordBotService;
import de.webalf.slotbot.util.bot.DiscordUserUtils;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static de.webalf.slotbot.util.permissions.PermissionHelper.getAuthoritiesOfLoggedInUser;

/**
 * @author Alf
 * @since 01.08.2022
 */
//TODO Use name and avatar of the user model instead of Discord fetch
@Component
@RequiredArgsConstructor
public class DiscordUserAssembler {
	private final DiscordBotService discordBotService;

	public static DiscordUserDto toDto(DiscordOAuthUser user) {
		if (user == null) {
			return null;
		}
		return DiscordUserDto.builder()
				.id(Long.toString(user.getId()))
				.name(user.getEffectiveName())
				.avatarUrl(user.getAvatarUrl())
				.authorities(getAuthoritiesOfLoggedInUser())
				.build();
	}

	/**
	 * Builds the dto with the global details of the linked discord user
	 *
	 * @param user user to build the dto for
	 */
	public DiscordUserDto toDto(@NonNull User user) {
		final DiscordUser discordUser = discordBotService.getUser(user.getDiscordId());
		return discordUser != null ? toDto(user, discordUser) : toUnknownDto(user);
	}

	/**
	 * Builds the dto with the details the linked discord user has in the given guild
	 *
	 * @param user  user to build the dto for
	 * @param guild guild to get the user details in
	 */
	public DiscordUserDto toDto(@NonNull User user, @NonNull Guild guild) {
		final DiscordGuildMember member = discordBotService.getGuildMember(user.getDiscordId(), guild.getDiscordId());
		return member != null ? toDto(user, member.getEffectiveName(), member.getAvatarUrl()) : toUnknownDto(user);
	}

	/**
	 * @param user        user to build the dto for, provides the id
	 * @param discordUser linked discord user, provides user details
	 */
	public static DiscordUserDto toDto(@NonNull User user, @NonNull DiscordUser discordUser) {
		return toDto(user, discordUser.getEffectiveName(), discordUser.getAvatarUrl());
	}

	/**
	 * Fallback for users whose discord user can't be resolved. The discord id is used as name, otherwise the id
	 *
	 * @param user user to build the dto for
	 */
	private static DiscordUserDto toUnknownDto(@NonNull User user) {
		final Long discordId = user.getDiscordId();
		return discordId != null
				? toDto(user, Long.toString(discordId), DiscordUserUtils.getAvatarUrl(discordId, null))
				: toDto(user, user.getIdString(), null);
	}

	private static DiscordUserDto toDto(@NonNull User user, String name, String avatarUrl) {
		return DiscordUserDto.builder()
				.id(user.getIdString())
				.name(name)
				.avatarUrl(avatarUrl)
				.build();
	}

	/**
	 * Returns the name of the user in the given guild
	 *
	 * @param user  user to get name for
	 * @param guild guild to get name in
	 * @return name of the user, {@link DiscordUser#UNKNOWN_USER_NAME} if the discord user can't be resolved
	 */
	public String getName(@NonNull User user, @NonNull Guild guild) {
		return discordBotService.getName(user.getDiscordId(), guild.getDiscordId());
	}
}

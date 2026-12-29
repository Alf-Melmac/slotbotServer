package de.webalf.slotbot.service.external;

import de.webalf.slotbot.model.external.discord.DiscordGuildMember;
import de.webalf.slotbot.model.external.discord.DiscordUser;
import de.webalf.slotbot.service.bot.BotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.requests.ErrorResponse;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.stereotype.Service;

/**
 * @author Alf
 * @since 27.01.2023
 */
@Service
@RequiredArgsConstructor
@Scope(proxyMode = ScopedProxyMode.TARGET_CLASS)
@Slf4j
public class DiscordBotService {
	static final String USER_CACHE = "botUser";

	private final BotService botService;
	private final DiscordBotService self;
	private final CacheManager cacheManager;

	/**
	 * Tries to build a {@link DiscordGuildMember}. If the {@link Guild#retrieveMemberById(long) member in the given guild}
	 * or {@link JDA#getGuildById(long) the guild} was not found it {@link JDA#retrieveUserById(long) retrieves the user}
	 * and builds a {@link DiscordGuildMember} containing only the {@link DiscordUser}.
	 *
	 * @param discordUserId  discord id of the user
	 * @param discordGuildId discord id of the guild to search member in
	 * @return the member or null if not resolvable
	 */
	@Cacheable("botGuildMember")
	public DiscordGuildMember getGuildMember(Long discordUserId, Long discordGuildId) {
		if (discordUserId == null) {
			return null;
		}
		final JDA jda = botService.getJda();
		if (jda == null) {
			throw new IllegalStateException("JDA is not available");
		}
		final Guild guild = discordGuildId != null ? jda.getGuildById(discordGuildId) : null;

		if (guild != null) {
			try {
				final Member member = guild.retrieveMemberById(discordUserId).complete();
				return DiscordGuildMember.fromJda(member);
			} catch (ErrorResponseException e) {
				if (e.getErrorResponse() != ErrorResponse.UNKNOWN_MEMBER) {
					log.warn("Failed to retrieve member {}", discordUserId, e);
					return null;
				}
			}
		}

		try {
			final User user = jda.retrieveUserById(discordUserId).complete();
			return DiscordGuildMember.builder().user(DiscordUser.fromJda(user)).build();
		} catch (ErrorResponseException _) {
			/*ignore*/
		}

		log.warn("Failed to retrieve user {}", discordUserId);
		return null;
	}

	/**
	 * Retrieves the discord user with the given id
	 *
	 * @param discordUserId discord id of the user
	 * @return the user or null if not resolvable
	 */
	@Cacheable(USER_CACHE)
	public DiscordUser getUser(Long discordUserId) {
		if (discordUserId == null) {
			return null;
		}
		final JDA jda = botService.getJda();
		if (jda == null) {
			throw new IllegalStateException("JDA is not available");
		}
		try {
			final User user = jda.retrieveUserById(discordUserId).complete();
			return DiscordUser.fromJda(user);
		} catch (ErrorResponseException e) {
			log.warn("Failed to retrieve user {}", discordUserId, e);
		}
		return null;
	}

	/**
	 * Returns the user from the cache of {@link #getUser(Long)} or, if not present there, from the JDA cache without
	 * requesting it from Discord
	 *
	 * @param discordUserId discord id of the user
	 * @return the cached user or null if the user is not cached
	 * @see JDA#getUserById(long)
	 */
	public DiscordUser getCachedUser(long discordUserId) {
		final Cache userCache = cacheManager.getCache(USER_CACHE);
		final DiscordUser cachedUser = userCache != null ? userCache.get(discordUserId, DiscordUser.class) : null;
		if (cachedUser != null) {
			return cachedUser;
		}

		final JDA jda = botService.getJda();
		if (jda == null) {
			return null;
		}
		final User user = jda.getUserById(discordUserId);
		return user != null ? DiscordUser.fromJda(user) : null;
	}

	/**
	 * Returns the name of the user in the given guild.
	 * If no user can be found it returns {@link DiscordUser#UNKNOWN_USER_NAME}
	 *
	 * @param discordUserId  discord id of the user to get name for
	 * @param discordGuildId discord id of the guild to get name in
	 * @return name of the user in the guild
	 */
	public String getName(Long discordUserId, Long discordGuildId) {
		final DiscordGuildMember guildMember = self.getGuildMember(discordUserId, discordGuildId);
		if (guildMember != null) {
			return guildMember.getEffectiveName();
		}
		return DiscordUser.UNKNOWN_USER_NAME;
	}
}

package de.webalf.slotbot.service.bot;

import de.webalf.slotbot.model.User;
import de.webalf.slotbot.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Wrapper for {@link UserService} to be used by discord bot
 *
 * @author Alf
 * @since 28.12.2026
 */
@Service
@RequiredArgsConstructor
public class UserBotService {
	private final UserService userService;

	public User find(long discordUserId) {
		return userService.findExistingByDiscordId(discordUserId);
	}

	/**
	 * @see UserService#findOrCreateByDiscordId(long)
	 */
	public User findOrCreate(long discordUserId) {
		return userService.findOrCreateByDiscordId(discordUserId);
	}
}

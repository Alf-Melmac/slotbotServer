package de.webalf.slotbot.service;

import de.webalf.slotbot.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Alf
 * @since 19.11.2021
 */
@Service
@Transactional
@RequiredArgsConstructor
public class UserUpdateService {
	private final UserService userService;
	private final EventCalendarService eventCalendarService;

	public Long updateSteamId(Long steamId) {
		final User user = userService.getLoggedIn();

		user.setSteamId64(steamId);

		return steamId;
	}

	public User updateSettings(boolean externalCalendarIntegrationActive) {
		final User user = userService.getLoggedIn();

		user.setExternalCalendarIntegrationActive(externalCalendarIntegrationActive);
		eventCalendarService.rebuildCalendar(user);

		return user;
	}
}

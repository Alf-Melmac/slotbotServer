package de.webalf.slotbot.configuration.authentication.website;

import de.webalf.slotbot.exception.ForbiddenException;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.service.BanService;
import de.webalf.slotbot.service.UserService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

/**
 * @author Alf
 * @since 29.10.2020
 */
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {
	private final DiscordOAuthUserService discordOAuthUserService;
	private final UserService userService;
	private final BanService banService;

	@Override
	public @NonNull OAuth2User loadUser(@NonNull OAuth2UserRequest userRequest) {
		final OAuth2User oAuth2User = super.loadUser(userRequest);

		final User user = userService.findOrCreateByDiscordId(DiscordOAuthUser.parseDiscordId(oAuth2User.getAttributes()));

		if (banService.isBanned(user)) {
			throw new ForbiddenException("You're banned.");
		}

		final long userId = user.getId();
		return new DiscordOAuthUser(userId, discordOAuthUserService.getApplicationAuthorities(userId), oAuth2User.getAttributes());
	}
}

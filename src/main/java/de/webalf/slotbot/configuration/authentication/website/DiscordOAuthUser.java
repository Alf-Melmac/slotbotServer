package de.webalf.slotbot.configuration.authentication.website;

import de.webalf.slotbot.util.bot.DiscordUserUtils;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.Collection;
import java.util.Map;

/**
 * OAuth user identified by its user id. Unlike {@link DefaultOAuth2User}, equality ignores the authorities, so the
 * user stays the same {@link SessionRegistry} principal when its authorities are refreshed.
 * <p>
 * Attributes are the user object returned by the discord oauth2 flow
 *
 * @author Alf
 * @see <a href="https://discord.com/developers/docs/resources/user#user-object">Discord User Object</a>
 * @since 27.01.2023
 */
@Getter
@EqualsAndHashCode(callSuper = false)
public final class DiscordOAuthUser extends DefaultOAuth2User {
	static final String ID_ATTRIBUTE_KEY = "id";
	static final String NAME_ATTRIBUTE_KEY = "username";
	private static final String GLOBAL_NAME_ATTRIBUTE_KEY = "global_name";
	private static final String AVATAR_ATTRIBUTE_KEY = "avatar";

	/**
	 * Id of the {@link de.webalf.slotbot.model.User user}. Not the Discord id
	 *
	 * @see #getDiscordId()
	 */
	private final long id;
	/**
	 * Discord id of the user, as provided by the discord oauth2 flow
	 *
	 * @see #getId()
	 */
	@EqualsAndHashCode.Exclude
	private final long discordId;

	DiscordOAuthUser(long id, Collection<? extends GrantedAuthority> authorities, @NonNull Map<String, Object> attributes) {
		super(authorities, attributes, NAME_ATTRIBUTE_KEY);
		this.id = id;
		this.discordId = parseDiscordId(attributes);
	}

	/**
	 * Reads the Discord id from the user attributes returned by the discord oauth2 flow
	 *
	 * @param attributes discord user object
	 * @return discord id
	 * @throws OAuth2AuthenticationException if the attributes are missing the id
	 */
	static long parseDiscordId(@NonNull Map<String, Object> attributes) {
		final String discordId = (String) attributes.get(ID_ATTRIBUTE_KEY);
		if (discordId == null) {
			throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info_response"), "Discord user info is missing the id");
		}
		return Long.parseLong(discordId);
	}

	/**
	 * @see DiscordUserUtils#getEffectiveName(String, String)
	 */
	public String getEffectiveName() {
		return DiscordUserUtils.getEffectiveName(getAttribute(GLOBAL_NAME_ATTRIBUTE_KEY), getName());
	}

	/**
	 * @see DiscordUserUtils#getAvatarUrl(long, String)
	 */
	public String getAvatarUrl() {
		return DiscordUserUtils.getAvatarUrl(getDiscordId(), getAttribute(AVATAR_ATTRIBUTE_KEY));
	}
}

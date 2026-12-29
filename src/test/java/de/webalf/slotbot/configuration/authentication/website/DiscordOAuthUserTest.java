package de.webalf.slotbot.configuration.authentication.website;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author Alf
 * @since 28.12.2026
 */
class DiscordOAuthUserTest {
	private static final long USER_ID = 12345;
	private static final long DISCORD_ID = 123456789012345678L;

	@Test
	void idIsUserIdAndDiscordIdIsReadFromAttributes() {
		final DiscordOAuthUser sut = DiscordOAuth2UserTestFactory.create(USER_ID);

		assertEquals(USER_ID, sut.getId());
		assertEquals(DiscordOAuth2UserTestFactory.discordIdOf(USER_ID), sut.getDiscordId());
	}

	@Test
	void avatarUrlIsBuiltFromDiscordId() {
		final DiscordOAuthUser sut = create(Map.of(
				DiscordOAuthUser.ID_ATTRIBUTE_KEY, Long.toString(DISCORD_ID),
				DiscordOAuthUser.NAME_ATTRIBUTE_KEY, "user",
				"avatar", "avatarHash"));

		assertThat(sut.getAvatarUrl())
				.contains("/avatars/" + DISCORD_ID + "/avatarHash")
				.doesNotContain("/" + USER_ID + "/");
	}

	@Test
	void usersWithSameIdAreEqual() {
		final DiscordOAuthUser sut = DiscordOAuth2UserTestFactory.createWithName(USER_ID, "oldName", "ROLE_OLD");

		assertEquals(DiscordOAuth2UserTestFactory.createWithName(USER_ID, "newName", "ROLE_NEW"), sut);
	}

	private static DiscordOAuthUser create(Map<String, Object> attributes) {
		return new DiscordOAuthUser(USER_ID, AuthorityUtils.NO_AUTHORITIES, attributes);
	}
}

package de.webalf.slotbot.feature.social_embed;

import de.webalf.slotbot.feature.social_embed.model.OpenGraph;
import de.webalf.slotbot.feature.social_embed.model.SocialEmbedType;
import de.webalf.slotbot.service.GuildService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

import static java.util.Objects.requireNonNullElseGet;

/**
 * @author Alf
 * @since 02.11.2026
 */
@Component
@RequiredArgsConstructor
public class GuildOpenGraphProvider implements OpenGraphProvider {
	private final GuildService guildService;

	@Override
	public SocialEmbedType type() {
		return SocialEmbedType.GUILDS;
	}

	@Override
	public Optional<OpenGraph> resolve(long id) {
		return guildService.find(id)
				.map(guild -> OpenGraph.builder()
						.title(guild.getGroupIdentifier())
						.url(guild.getBaseRedirectUrl() + "/guilds/" + guild.getId())
						.imageUrl(requireNonNullElseGet(guild.buildEmojiUrl(), guild::getLogo))
						.locale(guild.getLocale())
						.build());
	}
}

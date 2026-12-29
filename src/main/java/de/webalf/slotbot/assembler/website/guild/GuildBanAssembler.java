package de.webalf.slotbot.assembler.website.guild;

import de.webalf.slotbot.assembler.website.DiscordUserAssembler;
import de.webalf.slotbot.model.Ban;
import de.webalf.slotbot.model.dtos.website.guild.GuildBanDto;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.StreamSupport;

/**
 * @author Alf
 * @since 02.11.2024
 */
@Component
@RequiredArgsConstructor
public class GuildBanAssembler {
	private final DiscordUserAssembler discordUserAssembler;

	private GuildBanDto toDto(@NonNull Ban ban) {
		return GuildBanDto.builder()
				.user(discordUserAssembler.toDto(ban.getUser()))
				.reason(ban.getReason())
				.bannedAt(ban.getTimestamp())
				.build();
	}

	public List<GuildBanDto> toDtoList(Iterable<? extends Ban> bans) {
		return StreamSupport.stream(bans.spliterator(), false)
				.map(this::toDto)
				.toList();
	}
}

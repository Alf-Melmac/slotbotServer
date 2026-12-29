package de.webalf.slotbot.assembler.website.guild;

import de.webalf.slotbot.assembler.website.DiscordUserAssembler;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.GuildUser;
import de.webalf.slotbot.model.dtos.website.guild.UserInGuildDto;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * @author Alf
 * @since 18.01.2023
 */
@Component
@RequiredArgsConstructor
public class UserInGuildAssembler {
	private final DiscordUserAssembler discordUserAssembler;

	public UserInGuildDto toDto(@NonNull GuildUser guildUser, @NonNull Guild guild) {
		return UserInGuildDto.builder()
				.user(discordUserAssembler.toDto(guildUser.getUser(), guild))
				.role(guildUser.getRole())
				.build();
	}
}

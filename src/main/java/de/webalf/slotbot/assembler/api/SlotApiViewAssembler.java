package de.webalf.slotbot.assembler.api;

import de.webalf.slotbot.assembler.website.DiscordUserAssembler;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.Slot;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.dtos.api.SlotApiViewDto;
import de.webalf.slotbot.model.dtos.website.UserNameDto;
import de.webalf.slotbot.util.LongUtils;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.StreamSupport;

/**
 * @author Alf
 * @since 08.06.2023
 */
@Component
@RequiredArgsConstructor
final class SlotApiViewAssembler {
	private final DiscordUserAssembler discordUserAssembler;

	private SlotApiViewDto toViewDto(Slot slot) {
		return SlotApiViewDto.builder()
				.name(slot.getName())
				.number(slot.getNumber())
				.user(toUserNameDto(slot.getUser(), slot.getEvent().getOwnerGuild()))
				.build();
	}

	UserNameDto toUserNameDto(User user, @NonNull Guild guild) {
		if (user == null || user.isDefaultUser()) {
			return null;
		}

		return UserNameDto.builder()
				.id(user.getIdString())
				.steamId64(LongUtils.toString(user.getSteamId64()))
				.name(discordUserAssembler.getName(user, guild))
				.build();
	}

	List<SlotApiViewDto> toViewDtoList(Iterable<? extends Slot> slotList) {
		return StreamSupport.stream(slotList.spliterator(), false)
				.map(this::toViewDto)
				.toList();
	}
}

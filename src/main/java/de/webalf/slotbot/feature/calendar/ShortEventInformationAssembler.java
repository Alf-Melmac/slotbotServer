package de.webalf.slotbot.feature.calendar;

import de.webalf.slotbot.feature.calendar.dto.ShortEventInformationDto;
import de.webalf.slotbot.model.Event;
import lombok.NonNull;
import lombok.experimental.UtilityClass;

/**
 * @author Alf
 * @since 21.04.2022
 */
@UtilityClass
final class ShortEventInformationAssembler {
	ShortEventInformationDto toDto(@NonNull Event event) {
		final Event.SlotCounts slotCounts = event.getSlotCounts();
		return ShortEventInformationDto.builder()
				.emptySlotsCount(slotCounts.emptySlotsCount())
				.slotCount(slotCounts.slotCount())
				.emptyReserveSlotsCount(slotCounts.emptyReserveSlotsCount())
				.missionLength(event.getMissionLength())
				.build();
	}
}

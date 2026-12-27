package de.webalf.slotbot.model.dtos.api.event.view;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import de.webalf.slotbot.model.dtos.api.event.EventActionApiDto;
import de.webalf.slotbot.model.dtos.minimal.IdEntity;
import de.webalf.slotbot.model.dtos.minimal.MinimalEventFieldIdDto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Value;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Alf
 * @since 04.11.2020
 */
@EqualsAndHashCode(callSuper = true)
@Value
@SuperBuilder
//Just for the readability
@JsonPropertyOrder({"id", "hidden", "name", "dateTime", "estimatedEndDateTime", "creator", "eventType", "description", "missionType", "missionLength", "pictureUrl", "details", "reserveParticipating", "slotCount", "emptySlotsCount", "squadList"})
public class EventApiIdDto extends EventActionApiDto implements IdEntity {
	long id;

	boolean hidden;

	@Schema(examples = "2023-06-14T21:30", description = "Estimated end date and time in UTC. Guessed from the free text missionLength, defaults to one hour after dateTime")
	LocalDateTime estimatedEndDateTime;

	@Schema(description = "Number of slots excluding reserve")
	int slotCount;

	@Schema(description = "Number of empty slots excluding reserve")
	int emptySlotsCount;

	@Size(max = 22)
	List<MinimalEventFieldIdDto> details;

	List<SquadApiIdDto> squadList;
}

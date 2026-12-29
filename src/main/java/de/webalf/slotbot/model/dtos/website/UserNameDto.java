package de.webalf.slotbot.model.dtos.website;

import lombok.Builder;
import lombok.Value;

/**
 * @author Alf
 * @since 22.11.2020
 */
@Value
@Builder
public class UserNameDto {
	//String is needed, because the discord IDs exceed the maximum size of a JavaScript number
	String id;

	String steamId64;

	String name;
}

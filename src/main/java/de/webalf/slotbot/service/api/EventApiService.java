package de.webalf.slotbot.service.api;

import de.webalf.slotbot.assembler.api.event.EventApiAssembler;
import de.webalf.slotbot.exception.BusinessRuntimeException;
import de.webalf.slotbot.model.Event;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.dtos.api.event.creation.EventApiDto;
import de.webalf.slotbot.service.EventService;
import de.webalf.slotbot.service.UserService;
import de.webalf.slotbot.util.EventUtils;
import de.webalf.slotbot.util.permissions.ApiPermissionChecker;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static de.webalf.slotbot.util.permissions.ApiPermissionHelper.hasReadPermission;

/**
 * Wrapper for {@link EventService} to be used by the api endpoints
 *
 * @author Alf
 * @since 08.06.2023
 */
@Service
@Transactional
@RequiredArgsConstructor
public class EventApiService {
	private final EventService eventService;
	private final EventApiAssembler eventApiAssembler;
	private final MessageSource messageSource;
	private final GuildApiService guildApiService;
	private final UserService userService;

	/**
	 * In addition to {@link EventService#findById(long)}, the API access rights for the event are checked
	 */
	public Event findById(long eventId) {
		final Event event = eventService.findById(eventId);
		EventUtils.assertApiReadAccess(event);
		return event;
	}

	public List<Event> findAllBetween(@NonNull LocalDateTime start, @NonNull LocalDateTime end) {
		final long requestedDays = Duration.between(start, end).toDays();
		final Guild guild = guildApiService.getTokenGuild();
		if (requestedDays > 30) {
			throw BusinessRuntimeException.builder()
					.title(messageSource.getMessage("api.events.error.tooManyDays", new Long[]{requestedDays}, guild.getLocale()))
					.build();
		}
		return eventService.findAllBetween(start, end, hasReadPermission(false, guild.getId()), guild);
	}

	/**
	 * Creates a new event with values from the {@link EventApiDto}
	 *
	 * @param dto new event
	 * @return saved new event
	 */
	public Event create(@NonNull EventApiDto dto) {
		return eventService.save(eventApiAssembler.fromDto(dto));
	}

	public void delete(long eventId) {
		eventService.deleteEvent(eventId);
	}

	public Event slot(long eventId, int slotNumber, String userId) {
		final Event event = eventService.findById(eventId);
		ApiPermissionChecker.assertApiWriteAccess(event);

		//FIXME the api isn't yet able to use the SlottableException
		return eventService.slot(event, slotNumber, userService.findExisting(parseUserId(userId, event)));
	}

	/**
	 * Parses the given user id
	 *
	 * @param userId to parse
	 * @param event  event the user id is used for, provides the language of the error message
	 * @return user id
	 * @throws BusinessRuntimeException if the given id is not a number or the id of the default user
	 */
	private long parseUserId(String userId, @NonNull Event event) {
		try {
			final long parsedUserId = Long.parseLong(userId);
			if (parsedUserId != User.DEFAULT_USER_ID) { //Otherwise use #blockSlot
				return parsedUserId;
			}
		} catch (NumberFormatException _) {
			//Handled like the default user
		}
		throw BusinessRuntimeException.builder()
				.title(messageSource.getMessage("api.userId.error", null, event.getOwnerGuildLocale()))
				.build();
	}

	public Event blockSlot(long eventId, int slotNumber, String replacementText) {
		final Event event = eventService.findById(eventId);
		ApiPermissionChecker.assertApiWriteAccess(event);

		return eventService.blockSlot(event, slotNumber, replacementText);
	}

	public Event unslot(long eventId, int slotNumber) {
		final Event event = eventService.findById(eventId);
		ApiPermissionChecker.assertApiWriteAccess(event);

		return eventService.unslot(event, slotNumber);
	}
}

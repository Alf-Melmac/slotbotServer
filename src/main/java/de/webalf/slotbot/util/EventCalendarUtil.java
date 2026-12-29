package de.webalf.slotbot.util;

import de.webalf.slotbot.model.Event;
import lombok.NonNull;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.ComponentList;
import net.fortuna.ical4j.model.component.CalendarComponent;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Name;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.Url;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.UUID;

/**
 * @author Alf
 * @since 05.08.2021
 */
@UtilityClass
@Slf4j
public final class EventCalendarUtil {
	public static Calendar buildEventCalendar(@NonNull List<Event> eventList) {
		final ComponentList<CalendarComponent> calendarComponents = new ComponentList<>(
				eventList.stream()
						.map(EventCalendarUtil::buildVEvent)
						.toList()
		);

		return new Calendar(calendarComponents)
				.withProdId("-//Alf//Slotbot//DE")
				.withProperty(new Name("Slotbot Calendar"))
				.withDefaults()
				.getFluentTarget();
	}

	private static VEvent buildVEvent(@NonNull Event event) {
		final VEvent vEvent = new VEvent(event.getDateTimeAtUtcOffset(), event.getEstimatedEndDateTimeAtUtcOffset(), event.getName());
		final String eventUrl = event.getUrl();
		try {
			vEvent.add(new Url(new URI(eventUrl)));
		} catch (URISyntaxException _) {
			log.error("Event ({}) url '{}' isn't valid. Can't add to calendar", event.getId(), eventUrl);
		}

		final UUID id = UUID.nameUUIDFromBytes(ByteBuffer
				.allocate(Long.BYTES)
				.putLong(event.getId())
				.array());
		vEvent.add(new Uid(id.toString()));

		return vEvent;
	}

	private static final String ICS_FILE_EXTENSION = ".ics";
	private static final String GUILD_FILE_PREFIX = "guild-";

	/**
	 * Builds the calendar file name of a user
	 *
	 * @param userId id of the user
	 * @return file name
	 */
	public static String getUserCalendarName(long userId) {
		return userId + ICS_FILE_EXTENSION;
	}

	/**
	 * Builds the calendar file name of a guild
	 *
	 * @param guildId id of the guild
	 * @return file name
	 */
	public static String getGuildCalendarName(long guildId) {
		return GUILD_FILE_PREFIX + guildId + ICS_FILE_EXTENSION;
	}

	/**
	 * Checks if the given filename is a calendar file name as built by {@link #getUserCalendarName(long)} or
	 * {@link #getGuildCalendarName(long)}
	 */
	public static boolean isCalendarName(@NonNull String filename) {
		if (!filename.endsWith(ICS_FILE_EXTENSION)) {
			return false;
		}
		final String id = StringUtils.stripPrefixIfExists(filename.substring(0, filename.length() - ICS_FILE_EXTENSION.length()), GUILD_FILE_PREFIX);
		try {
			Long.parseLong(id);
			return true;
		} catch (NumberFormatException _) {
			return false;
		}
	}
}

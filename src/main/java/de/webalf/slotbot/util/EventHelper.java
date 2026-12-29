package de.webalf.slotbot.util;

import de.webalf.slotbot.feature.requirement.model.Requirement;
import de.webalf.slotbot.model.Event;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.Slot;
import de.webalf.slotbot.model.Squad;
import de.webalf.slotbot.model.external.discord.DiscordUser;
import de.webalf.slotbot.util.bot.MentionUtils;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.ScheduledEvent;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.exceptions.HttpException;
import net.dv8tion.jda.api.managers.ScheduledEventManager;
import net.dv8tion.jda.api.requests.restaction.ScheduledEventAction;
import net.dv8tion.jda.api.utils.AttachmentProxy;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.time.Instant;
import java.time.temporal.TemporalAccessor;
import java.util.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;

import static de.webalf.slotbot.util.bot.EmbedUtils.addField;
import static net.dv8tion.jda.api.utils.TimeFormat.DATE_TIME_SHORT;

/**
 * @author Alf
 * @since 05.01.2022
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventHelper {
	private final MessageSource messageSource;

	public MessageEmbed buildDetailsEmbed(@NonNull Event event, @NonNull Locale guildLocale) {
		EmbedBuilder embedBuilder = new EmbedBuilder()
				.setColor(Color.decode(event.getEventType().getColor()))
				.setTitle(event.getName(), event.getUrl())
				.setDescription(toMarkdown(event.getDescription(), MessageEmbed.DESCRIPTION_MAX_LENGTH, true, event::getId))
				.setThumbnail(event.getPictureUrl())
				.setFooter(messageSource.getMessage("bot.embed.event.footer", new String[]{event.getEventType().getName(), event.getCreator()}, guildLocale))
				.setTimestamp(Instant.now());

		if (event.isHidden()) {
			embedBuilder.setImage("https://slotbot.de/backend/userContent/1/hidden_event.jpg");
		}

		addFields(embedBuilder, event, guildLocale);

		return embedBuilder.build();
	}

	private static String toMarkdown(String text, int maxLength, boolean warnOversized, LongSupplier eventId) {
		final String markdown = DiscordMarkdown.toMarkdown(text);
		if (markdown == null) {
			return null;
		}
		if (markdown.length() > maxLength) {
			if (warnOversized) {
				log.warn("Event field text too long. {} of {} - {}", markdown.length(), maxLength, eventId.getAsLong());
			}
			return markdown.substring(0, maxLength);
		}
		return markdown;
	}

	private void addFields(@NonNull EmbedBuilder embedBuilder, @NonNull Event event, @NonNull Locale guildLocale) {
		addField(messageSource.getMessage("bot.embed.event.details.schedule", null, guildLocale),
				buildScheduleField(event.getDateTimeAtUtcOffset(), event.getMissionLength(), guildLocale),
				embedBuilder);
		addField(messageSource.getMessage("bot.embed.event.details.missionType", null, guildLocale),
				event.getMissionType(),
				true,
				embedBuilder);
		addField(messageSource.getMessage("bot.embed.event.details.reserveParticipating", null, guildLocale),
				buildReserveParticipatingField(event.getReserveParticipating(), guildLocale),
				true,
				embedBuilder);
		event.getDetails().forEach(field -> {
			String text = field.getText();
			if ("true".equals(text)) {
				text = messageSource.getMessage("yes", null, guildLocale);
			} else if ("false".equals(text)) {
				text = messageSource.getMessage("no", null, guildLocale);
			} else {
				text = toMarkdown(text, MessageEmbed.VALUE_MAX_LENGTH, true, event::getId);
			}
			addField(field.getTitle(), text, true, embedBuilder);
		});
	}

	private String buildScheduleField(TemporalAccessor eventDateTime, String missionLength, @NonNull Locale guildLocale) {
		final String dateTimeText = DATE_TIME_SHORT.format(eventDateTime) + (guildLocale.getLanguage().equals("de") ? " Uhr" : "");
		return StringUtils.isNotEmpty(missionLength) ?
				messageSource.getMessage("bot.embed.event.details.schedule.text", new String[]{dateTimeText, missionLength}, guildLocale) : dateTimeText;
	}

	private String buildReserveParticipatingField(Boolean reserveParticipating, @NonNull Locale guildLocale) {
		if (reserveParticipating == null) {
			return null;
		}
		return messageSource.getMessage(reserveParticipating ? "yes" : "no", null, guildLocale);
	}

	/**
	 * Returns the slotlist for the given guild as content of a Discord message.
	 * The list includes messages that do not exceed the discord message size limit
	 *
	 * @param event       event to build slotlist message for
	 * @param guildId     discord id of the guild
	 * @param guildLocale localisation of the message
	 * @return slotlist
	 */
	public List<String> buildSlotList(@NonNull Event event, long guildId, @NonNull Locale guildLocale) {
		StringBuilder slotListText = new StringBuilder("__**").append(messageSource.getMessage("event.slotlist.title", null, guildLocale)).append("**__");
		addRequirements(slotListText, event.getRequirements());
		List<String> messages = new ArrayList<>();
		for (Squad squad : event.getSquadList()) {
			final StringBuilder squadText = toSlotList(squad, guildId);

			//Message can't fit new lines for new squad must start new message
			if (slotListText.length() + 2 > Message.MAX_CONTENT_LENGTH) {
				messages.add(slotListText.toString());
				slotListText = new StringBuilder();
			}

			//Existing message size + 2 new line + new line may not exceed maximum discord message size
			if (slotListText.length() + 2 + squadText.length() > Message.MAX_CONTENT_LENGTH) {
				slotListText.append("\n"); //New squad

				final List<String> splitSquadText = new ArrayList<>(Arrays.asList(squadText.toString().split("\\n"))); //Split squad text on every slot
				String nextSlotText = ListUtils.shift(splitSquadText);
				//noinspection ConstantConditions We know the squadText is bigger than the content length, nextSlotText will exist before reaching null values
				while (slotListText.length() + 1 + nextSlotText.length() < Message.MAX_CONTENT_LENGTH) { //Add slots until there is no more space in the message
					slotListText.append("\n").append(nextSlotText);
					nextSlotText = ListUtils.shift(splitSquadText);
				}

				messages.add(slotListText.toString());
				slotListText = new StringBuilder(nextSlotText).append("\n").append(String.join("\n", splitSquadText)); //Next slot list message must contain the rest of the squad
			} else {
				//First squad in new message doesn't need a leading new line
				if (!slotListText.isEmpty()) {
					slotListText.append("\n\n");
				}
				slotListText.append(squadText);
			}
		}
		messages.add(slotListText.toString());

		return messages;
	}

	/**
	 * Prepares the squad to be used in the slotlist
	 *
	 * @param guildId to prepare slotlist for
	 * @return squad in discord message format
	 */
	private static StringBuilder toSlotList(@NonNull Squad squad, long guildId) {
		StringBuilder squadText = new StringBuilder("**").append(squad.getName()).append("**");
		final Guild reservedFor = squad.getReservedFor();
		if (reservedFor != null) {
			squadText.append(" [").append(reservedFor.getGroupIdentifier()).append("]");
		}

		addRequirements(squadText, squad.getRequirements());

		for (Slot slot : squad.getSlotList()) {
			squadText.append("\n").append(toSlotList(slot, guildId, reservedFor, squad.getSlotList()));
		}
		return squadText;
	}

	/**
	 * Prepares the slot to be used in the slotlist
	 *
	 * @param guildId          in which the slotlist will be printed
	 * @param squadReservedFor fallback if slot is not reserved
	 * @param squadSlots       all slots of the squad containing this slot
	 * @return slot in discord message format
	 */
	private static StringBuilder toSlotList(@NonNull Slot slot, long guildId, Guild squadReservedFor, List<Slot> squadSlots) {
		StringBuilder slotText = new StringBuilder();

		boolean notReservedForOthers;
		final Guild reservedFor = slot.getReservedFor();
		if (reservedFor != null) { //Slot is reserved
			notReservedForOthers = Objects.equals(reservedFor.getDiscordId(), guildId);
		} else { //Use reservedFor of Squad
			notReservedForOthers = squadReservedFor == null || Objects.equals(squadReservedFor.getDiscordId(), guildId);
		}

		final boolean isEmpty = slot.getUser() == null;
		final boolean isFree = isEmpty && notReservedForOthers;
		if (isFree) {
			slotText.append("**");
		}
		slotText.append(slot.getNumber()).append(" ").append(slot.getName());
		if (isFree) {
			slotText.append("**");
		}

		final Guild reservedForDisplay = SlotUtils.getEffectiveReservedForDisplay(reservedFor, squadReservedFor, squadSlots);
		if (reservedForDisplay != null) {
			slotText.append(" [").append(reservedForDisplay.getGroupIdentifier()).append("]");
		}

		addRequirements(slotText, slot.getRequirements());

		slotText.append(":");

		final boolean isBlocked = !isEmpty && slot.getUser().isDefaultUser();
		if (!isEmpty && !isBlocked) {
			final Long discordUserId = slot.getUser().getDiscordId();
			//TODO Use name of the user model
			slotText.append(" ").append(discordUserId != null ? MentionUtils.getUserAsMention(discordUserId) : DiscordUser.UNKNOWN_USER_NAME);
		} else if (isBlocked) {
			slotText.append(" *").append(slot.getReplacementTextOrDefault()).append("*");
		}
		return slotText;
	}

	private static void addRequirements(StringBuilder text, Set<Requirement> requirements) {
		if (requirements.isEmpty()) {
			return;
		}
		text.append(" | ")
				.append(requirements.stream().map(requirement -> {
					final String abbreviation = requirement.getAbbreviation();
					return StringUtils.isEmpty(abbreviation) ? requirement.getName() : abbreviation;
				}).collect(Collectors.joining(", ")));
	}

	public static CompletableFuture<ScheduledEvent> submitScheduledEvent(@NonNull Event event, @NonNull GuildChannel channel, @NonNull Message eventEmbed) {
		final ScheduledEventAction action = channel.getGuild()
				.createScheduledEvent(
						event.getName(),
						channel.getJumpUrl(),
						event.getDateTimeAtUtcOffset(),
						event.getEstimatedEndDateTimeAtUtcOffset())
				.setDescription(EventHelper.buildScheduledEventDescription(event));

		return getEmbedThumbnailProxy(event, eventEmbed)
				.map(proxy -> proxy.downloadAsIcon()
						.thenCompose(icon -> action.setImage(icon).submit())
						.exceptionallyCompose(ex -> {
							final Throwable cause = ex instanceof CompletionException ? ex.getCause() : ex;
							if (cause instanceof HttpException && "403: ".equals(cause.getMessage())) {
								log.warn("Failed to create scheduled event for event {}. Guessing that the image upload failed {}, retrying without image", event.getId(), event.getPictureUrl());
								return action.submit();
							}
							return CompletableFuture.failedFuture(cause);
						}))
				.orElseGet(action::submit);
	}

	public static void updateScheduledEvent(@NonNull Event event, @NonNull ScheduledEvent scheduledEvent, @NonNull Message eventEmbed) {
		final ScheduledEventManager manager = scheduledEvent.getManager()
				.setName(event.getName())
				.setLocation(eventEmbed.getGuildChannel().getJumpUrl())
				.setStartTime(event.getDateTimeAtUtcOffset())
				.setEndTime(event.getEstimatedEndDateTimeAtUtcOffset())
				.setDescription(EventHelper.buildScheduledEventDescription(event));

		getEmbedThumbnailProxy(event, eventEmbed)
				.ifPresentOrElse(
						proxy -> proxy.downloadAsIcon().thenAccept(icon -> manager.setImage(icon).queue()),
						manager::queue
				);
	}

	private static String buildScheduledEventDescription(@NonNull Event event) {
		final String description = "<p>" + event.getUrl() + "</p>" + event.getDescription();
		return toMarkdown(description, ScheduledEvent.MAX_DESCRIPTION_LENGTH, false, event::getId);
	}

	private static Optional<AttachmentProxy> getEmbedThumbnailProxy(@NonNull Event event, @NonNull Message eventEmbed) {
		return Optional.ofNullable(event.getPictureUrl())
				.map(_ -> eventEmbed.getEmbeds().getFirst().getThumbnail())
				.map(MessageEmbed.Thumbnail::getProxy);
	}
}

package de.webalf.slotbot.service.bot;

import de.webalf.slotbot.feature.requirement.model.Requirement;
import de.webalf.slotbot.feature.slot_rules.Slottable;
import de.webalf.slotbot.model.Event;
import de.webalf.slotbot.model.dtos.EventDiscordInformationDto;
import de.webalf.slotbot.model.event.EventArchiveInitializedEvent;
import de.webalf.slotbot.service.EventService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.entities.Guild;
import org.hibernate.Hibernate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static net.dv8tion.jda.api.components.selections.SelectMenu.OPTIONS_MAX_AMOUNT;

/**
 * Wrapper for {@link EventService} to be used by discord bot
 *
 * @author Alf
 * @since 04.01.2021
 */
@Service
@Transactional
@RequiredArgsConstructor
public class EventBotService {
	private final EventService eventService;
	private final UserBotService userBotService;
	private final GuildBotService guildBotService;
	private final EventDiscordInformationBotService eventDiscordInformationBotService;
	private final ApplicationEventPublisher eventPublisher;

	public Event findById(long eventId) {
		final Event event = eventService.findById(eventId);
		//Manually initialize requirements for later usage outside the transaction.
		// Every other solution I tried , e.g. EntityGraph, produced duplicate slots or didn't work
		Hibernate.initialize(event.getRequirements());
		event.getSquadList().forEach(squad -> {
			Hibernate.initialize(squad.getRequirements());
			squad.getSlotList().forEach(slot -> Hibernate.initialize(slot.getRequirements()));
		});
		return event;
	}

	public Optional<Event> findByChannel(long channel) {
		return eventService.findOptionalByChannel(channel);
	}

	public Event findByChannelOrThrow(long channel) {
		return eventService.findByChannel(channel);
	}

	public List<Event> findNotAssignedInFutureForSelect(de.webalf.slotbot.model.Guild guild) {
		return eventService.findNotAssignedInFutureForSelect(guild, OPTIONS_MAX_AMOUNT);
	}

	public List<Event> findForeignNotAssignedInFutureForSelect(de.webalf.slotbot.model.Guild guild) {
		return eventService.findForeignNotAssignedInFutureForSelect(guild, OPTIONS_MAX_AMOUNT);
	}

	public void addDiscordInformation(long eventId, EventDiscordInformationDto dto) {
		eventService.addDiscordInformation(eventId, dto);
	}

	public void archiveEvent(Guild guild, long channel) {
		eventDiscordInformationBotService.removeByChannel(guild.getIdLong(), channel);
	}

	public void retriggerArchiveEvents(@NonNull Guild guild) {
		final de.webalf.slotbot.model.Guild persistentGuild = guildBotService.find(guild.getIdLong());
		eventService.findAllInPast(persistentGuild)
				.forEach(event -> eventPublisher.publishEvent(EventArchiveInitializedEvent.builder()
						.event(event)
						.guild(persistentGuild)
						.discordGuild(guild)
						.build()));
	}

	public Slottable getSlottable(long channel, int slotNumber, long discordUserId) {
		final Slottable slottable = eventService.getSlottable(findByChannelOrThrow(channel), slotNumber, userBotService.findOrCreate(discordUserId));
		//Manually initialize requirement lists for later usage outside the transaction.
		for (Requirement requirement : slottable.requirementsNotMet()) {
			Hibernate.initialize(requirement.getRequirementList());
		}
		return slottable;
	}

	public void slot(long channel, int slotNumber, long discordUserId) {
		eventService.slot(findByChannelOrThrow(channel), slotNumber, userBotService.findOrCreate(discordUserId));
	}

	public void blockSlot(long channel, int slotNumber, String replacementText) {
		eventService.blockSlot(findByChannelOrThrow(channel), slotNumber, replacementText);
	}

	public void unslot(long channel, long discordUserId) {
		eventService.unslot(findByChannelOrThrow(channel), userBotService.find(discordUserId)); //Unknown users aren't slotted
	}

	public void unslot(long channel, int slotNumber) {
		eventService.unslot(findByChannelOrThrow(channel), slotNumber);
	}

	public void randomSlot(long channel, long discordUserId) {
		eventService.randomSlot(channel, userBotService.findOrCreate(discordUserId));
	}

	public void addSlot(long channel, int squadNumber, Integer slotNumber, String slotName) {
		eventService.addSlot(findByChannelOrThrow(channel), squadNumber, slotNumber, slotName);
	}

	public void delSlot(long channel, int slotNumber) {
		eventService.deleteSlot(findByChannelOrThrow(channel), slotNumber);
	}

	public void renameSquad(long channel, int slotNumber, String squadName) {
		eventService.renameSquad(findByChannelOrThrow(channel), slotNumber, squadName);
	}

	public void renameSlot(long channel, int slotNumber, String slotName) {
		eventService.renameSlot(findByChannelOrThrow(channel), slotNumber, slotName);
	}

	public List<Long> findAllParticipantDiscordIds(long channel) {
		return eventService.findAllParticipantDiscordIds(channel);
	}

	public void interested(long scheduledEventId, long discordUserId) {
		eventService.interested(scheduledEventId, discordUserId);
	}

	public void interestRemoved(long scheduledEventId, long discordUserId) {
		eventService.interestRemoved(scheduledEventId, discordUserId);
	}
}

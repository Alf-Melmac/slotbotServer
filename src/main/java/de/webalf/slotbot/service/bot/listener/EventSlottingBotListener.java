package de.webalf.slotbot.service.bot.listener;

import de.webalf.slotbot.feature.swap.SwapRequestService;
import de.webalf.slotbot.feature.swap.event.SwapRequestAcceptedEvent;
import de.webalf.slotbot.feature.swap.event.SwapRequestCreatedEvent;
import de.webalf.slotbot.feature.swap.event.SwapRequestDeclinedEvent;
import de.webalf.slotbot.model.*;
import de.webalf.slotbot.model.event.InterestedWithoutSlotEvent;
import de.webalf.slotbot.model.event.SlotUserChangedEvent;
import de.webalf.slotbot.service.EventService;
import de.webalf.slotbot.util.DateUtils;
import de.webalf.slotbot.util.bot.DirectMessageHelper;
import de.webalf.slotbot.util.bot.MentionUtils;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Locale;

import static de.webalf.slotbot.service.bot.command.event.Swap.SWAP_ACCEPT;
import static de.webalf.slotbot.service.bot.command.event.Swap.SWAP_DECLINE;
import static de.webalf.slotbot.util.bot.ButtonUtils.buildButtonId;

/**
 * @author Alf
 * @since 05.08.2023
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventSlottingBotListener {
	private final DirectMessageHelper directMessageHelper;
	private final MessageSource messageSource;
	private final EventService eventService;
	private final SwapRequestService swapRequestService;
	private final ApplicationEventPublisher eventPublisher;

	@EventListener
	@Async
	public void slottingUpdate(@NonNull SlotUserChangedEvent changedEvent) {
		final Event event = changedEvent.event();
		final Locale guildLocale = event.getOwnerGuildLocale();

		if (changedEvent.previousUserIs()) {
			directMessageHelper.sendDmToRecipient(changedEvent.previousUser(),
					messageSource.getMessage("event.unslotted", new String[]{event.getName(), event.getDateTimeInDiscordFormat()}, guildLocale));
		}

		if (changedEvent.currentUserIs()) {
			final User currentUser = changedEvent.currentUser();
			final Slot slot = changedEvent.slot();
			directMessageHelper.sendDmToRecipient(currentUser,
					messageSource.getMessage("event.slotted", new String[]{event.getName(), event.getDateTimeInDiscordFormat(), Integer.toString(slot.getNumber()), slot.getName()}, guildLocale));
			final Guild ownerGuild = event.getOwnerGuild();
			if (ownerGuild.isAMB()) {
				longTimeNoSee(currentUser, ownerGuild);
			}
		}
	}

	/**
	 * Welcomes the user if he slots for the first time.
	 * If the last event slotting is more than 3 months in the past the user gets an additional message.
	 *
	 * @param user       user that slots
	 * @param ownerGuild guild the event is hosted in
	 */
	private void longTimeNoSee(@NonNull User user, @NonNull Guild ownerGuild) {
		eventService.findLastEventOfUserInGuild(user, ownerGuild).ifPresentOrElse(lastEvent -> {
					if (lastEvent.getDateTime().plusMonths(3).isBefore(DateUtils.now())) {
						directMessageHelper.sendDmToRecipient(user, "Über drei Monate haben wir dich nicht mehr gesehen. Schau doch gerne mal wieder öfter vorbei. Falls du einen neuen Technikcheck brauchst oder andere Fragen hast, melde dich doch bitte bei <@327385716977958913>.");
					}
				}, () ->
						directMessageHelper.sendDmToRecipient(user, "Schön dich bei Arma macht Bock begrüßen zu dürfen. Falls du vor deiner Teilnahme einen Technikcheck machen möchtest, oder sonstige Fragen hast, melde dich bitte bei <@327385716977958913>. Ansonsten wünschen wir dir viel Spaß!")
		);
	}

	@EventListener
	@Async
	public void swapRequestCreated(@NonNull SwapRequestCreatedEvent swapRequest) {
		final Long foreignDiscordId = swapRequest.foreign().getDiscordId();
		final Long requesterDiscordId = swapRequest.requester().getDiscordId();
		final Locale locale = swapRequest.event().getOwnerGuildLocale();
		final Slot requesterSlot = swapRequest.requesterSlot();
		final Slot foreignSlot = swapRequest.foreignSlot();
		final SwapRequestDeclinedEvent undeliverableEvent = SwapRequestDeclinedEvent.builder()
				.swapRequestId(swapRequest.swapRequestId())
				.requesterDiscordUserId(requesterDiscordId)
				.foreignDiscordUserId(foreignDiscordId)
				.locale(locale)
				.build();
		if (foreignDiscordId == null || requesterDiscordId == null) {
			log.debug("Declining swap request {}, not both users can be reached via Discord", swapRequest.swapRequestId());
			directMessageHelper.sendDmToRecipient(swapRequest.requester(), messageSource.getMessage("event.swapRequest.unreachable", new String[]{
					Integer.toString(foreignSlot.getNumber()),
					foreignSlot.getName(),
					swapRequest.event().getName()
			}, locale));
			eventPublisher.publishEvent(undeliverableEvent);
			return;
		}
		directMessageHelper.sendDmToRecipient(
				foreignDiscordId,
				messageSource.getMessage("event.swapRequest", new String[]{
						MentionUtils.getUserAsMention(requesterDiscordId),
						Integer.toString(requesterSlot.getNumber()),
						requesterSlot.getName(),
						swapRequest.event().getName(),
						Integer.toString(foreignSlot.getNumber()),
						foreignSlot.getName()
				}, locale),
				dmMessage -> swapRequestService.addMessageId(swapRequest.swapRequestId(), dmMessage.getIdLong()),
				_ -> {
					directMessageHelper.sendDmToRecipient(requesterDiscordId, messageSource.getMessage("event.swapRequest.error", new String[]{MentionUtils.getUserAsMention(foreignDiscordId)}, locale));
					eventPublisher.publishEvent(undeliverableEvent);
				},
				Button.success(buildButtonId(SWAP_ACCEPT, Long.toString(swapRequest.swapRequestId())), messageSource.getMessage("accept", null, locale)),
				Button.danger(buildButtonId(SWAP_DECLINE, Long.toString(swapRequest.swapRequestId())), messageSource.getMessage("decline", null, locale))
		);
	}

	@EventListener
	@Async
	public void swapRequestAccepted(@NonNull SwapRequestAcceptedEvent acceptedEvent) {
		final Long requestedDiscordUserId = acceptedEvent.requestedDiscordUserId();
		if (requestedDiscordUserId == null) { //Without discord id no DM was sent
			return;
		}
		directMessageHelper.deleteDmOfRecipient(requestedDiscordUserId, acceptedEvent.messageId());
	}

	@EventListener
	@Async
	public void swapRequestDeclined(@NonNull SwapRequestDeclinedEvent declinedEvent) {
		final Long messageId = declinedEvent.messageId();
		final Long requesterDiscordUserId = declinedEvent.requesterDiscordUserId();
		final Long foreignDiscordUserId = declinedEvent.foreignDiscordUserId();
		if (messageId == null || requesterDiscordUserId == null || foreignDiscordUserId == null) {
			return;
		}
		directMessageHelper.editDmOfRecipientAndRemoveComponents(foreignDiscordUserId, messageId,
				messageSource.getMessage("bot.button.swap.declined.decliner", new String[]{MentionUtils.getUserAsMention(requesterDiscordUserId)}, declinedEvent.locale()));
		directMessageHelper.sendDmToRecipient(requesterDiscordUserId, messageSource.getMessage("bot.button.swap.declined.requester", new String[]{MentionUtils.getUserAsMention(foreignDiscordUserId)}, declinedEvent.locale()));
	}

	@EventListener
	@Async
	public void interestedWithoutSlot(@NonNull InterestedWithoutSlotEvent interestedEvent) {
		final EventDiscordInformation discordInformation = interestedEvent.discordInformation();
		final Event event = discordInformation.getEvent();
		final Locale guildLocale = event.getOwnerGuildLocale();

		directMessageHelper.sendDmToRecipient(interestedEvent.discordUserId(),
				messageSource.getMessage("scheduledEvent.interestedWithoutSlot", new String[]{event.getName()}, guildLocale),
				Button.link(
						GuildChannel.JUMP_URL.formatted(discordInformation.getGuild().getDiscordId(), discordInformation.getChannel()),
						messageSource.getMessage("scheduledEvent.link", null, guildLocale)
				));
	}
}

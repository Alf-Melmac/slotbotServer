package de.webalf.slotbot.feature.swap.event;

import lombok.Builder;
import lombok.NonNull;

import java.util.Locale;

/**
 * Event to notify about a declined swap request
 *
 * @param requesterDiscordUserId discord id of the requesting user, null if the user has none
 * @param foreignDiscordUserId   discord id of the user the swap was requested from, null if the user has none
 * @author Alf
 * @since 22.08.2023
 */
@Builder
public record SwapRequestDeclinedEvent(long swapRequestId,
									   Long requesterDiscordUserId,
									   Long foreignDiscordUserId,
									   Long messageId,
									   @NonNull Locale locale) {}

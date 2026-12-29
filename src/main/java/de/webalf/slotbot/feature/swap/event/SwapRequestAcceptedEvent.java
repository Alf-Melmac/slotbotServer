package de.webalf.slotbot.feature.swap.event;

import lombok.Builder;

/**
 * Event to notify about an accepted and performed swap request
 *
 * @param requestedDiscordUserId discord id of the user the swap was requested from, null if the user has none
 * @param messageId              message that was used to accept the swap
 * @author Alf
 * @since 22.08.2023
 */
@Builder
public record SwapRequestAcceptedEvent(Long requestedDiscordUserId,
                                       long messageId) {}

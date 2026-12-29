package de.webalf.slotbot.feature.action_log.model;

import java.util.Set;

/**
 * @author Alf
 * @since 06.09.2020
 */
public enum LogAction {
	SLOT,
	UNSLOT,
	SWAP,
	EVENT_DELETE,
	BAN,
	UNBAN;

	/**
	 * Actions whose {@link ActionLog#getActionObjectId() action object} is an event. For the other actions it's the
	 * affected user
	 */
	public static final Set<LogAction> EVENT_ACTIONS = Set.of(SLOT, UNSLOT, SWAP, EVENT_DELETE);
}

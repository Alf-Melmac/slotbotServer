package de.webalf.slotbot.feature.action_log.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author Alf
 * @since 29.12.2026
 */
class LogActionTest {
	/**
	 * Event and user ids can be equal. Event actions must therefore never include actions on users, otherwise deleting
	 * an event deletes the logs of the user with the same id
	 */
	@ParameterizedTest
	@EnumSource(LogAction.class)
	void eventActionsContainOnlyActionsOnEvents(LogAction action) {
		final boolean isEventAction = switch (action) {
			case SLOT, UNSLOT, SWAP, EVENT_DELETE -> true;
			case BAN, UNBAN -> false; // Action object is the banned user
		};

		assertEquals(isEventAction, LogAction.EVENT_ACTIONS.contains(action));
	}
}

package de.webalf.slotbot.feature.action_log;

import de.webalf.slotbot.feature.action_log.model.ActionLog;
import de.webalf.slotbot.feature.action_log.model.LogAction;
import de.webalf.slotbot.model.Event;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.util.DateUtils;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

/**
 * @author Alf
 * @since 06.09.2020
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ActionLogService {
	private final ActionLogRepository logRepository;

	public void logEventAction(@NonNull LogAction action, @NonNull Event event, @NonNull User... users) {
		Duration timeGap = Duration.between(DateUtils.now(), event.getDateTime());
		for (User user : users) {
			logAction(action, timeGap, event.getId(), user);
		}
	}

	public void logAction(@NonNull LogAction action, long actionObjectId, @NonNull User user) {
		logAction(action, null, actionObjectId, user);
	}

	private void logAction(@NonNull LogAction action, Duration timeGap, long actionObjectId, @NonNull User user) {
		if (user.isDefaultUser()) {
			return;
		}

		ActionLog actionLog = ActionLog.builder()
				.action(action)
				.timeGap(timeGap)
				.actionObjectId(actionObjectId)
				.user(user)
				.build();
		logRepository.save(actionLog);
	}

	/**
	 * Returns the logs of the given event
	 *
	 * @param eventId id of the event
	 * @return event logs
	 */
	List<ActionLog> getEventActionLogs(long eventId) {
		return logRepository.findByActionObjectIdAndActionInOrderByTimeGapAsc(eventId, LogAction.EVENT_ACTIONS);
	}

	/**
	 * Removes the logs of the given event
	 *
	 * @param eventId id of the event
	 */
	public void removeEventActionLogs(long eventId) {
		logRepository.deleteByActionObjectIdAndActionIn(eventId, LogAction.EVENT_ACTIONS);
	}
}

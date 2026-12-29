package de.webalf.slotbot.feature.action_log;

import de.webalf.slotbot.feature.action_log.model.ActionLog;
import de.webalf.slotbot.feature.action_log.model.LogAction;
import de.webalf.slotbot.repository.SuperIdEntityJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

/**
 * @author Alf
 * @since 06.09.2020
 */
@Repository
public interface ActionLogRepository extends SuperIdEntityJpaRepository<ActionLog> {
	List<ActionLog> findByActionObjectIdAndActionInOrderByTimeGapAsc(long actionObjectId, Set<LogAction> actions);

	void deleteByActionObjectIdAndActionIn(long actionObjectId, Set<LogAction> actions);
}

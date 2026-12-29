package de.webalf.slotbot.repository;

import de.webalf.slotbot.model.AbstractDiscordLinkable;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Optional;

/**
 * Repository for entities that can be linked to a Discord entity
 *
 * @author Alf
 * @since 28.12.2026
 */
@NoRepositoryBean
public interface DiscordLinkableJpaRepository<T extends AbstractDiscordLinkable> extends SuperIdEntityJpaRepository<T> {
	/**
	 * @param discordId discord id of the linked entity
	 * @return entity linked to the given discord id or empty optional
	 */
	Optional<T> findByDiscordId(long discordId);
}

package de.webalf.slotbot.repository;

import de.webalf.slotbot.model.User;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * @author Alf
 * @since 06.09.2020
 */
@Repository
public interface UserRepository extends DiscordLinkableJpaRepository<User> {
	/**
	 * Inserts the {@link User#DEFAULT_USER_ID default user}. Saving it as entity isn't possible, because an entity with
	 * a generated id can't be created with a given id
	 */
	@Modifying
	@Query("INSERT INTO User (id) VALUES (de.webalf.slotbot.model.User.DEFAULT_USER_ID)")
	void insertDefaultUser();
}

package de.webalf.slotbot.service;

import de.webalf.slotbot.exception.ResourceNotFoundException;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.repository.UserRepository;
import de.webalf.slotbot.util.permissions.PermissionHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static de.webalf.slotbot.util.permissions.PermissionHelper.getPotentiallyLoggedInUserId;

/**
 * @author Alf
 * @since 06.09.2020
 */
@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
	private final UserRepository userRepository;

	/**
	 * Returns the user linked to the given Discord user
	 *
	 * @param discordId Discord snowflake of the user
	 * @return user linked to the given Discord user or empty optional
	 */
	public Optional<User> findByDiscordId(long discordId) {
		return userRepository.findByDiscordId(discordId);
	}

	/**
	 * Finds the user linked to the given Discord user, or creates a new one if none is linked yet
	 *
	 * @param discordId Discord snowflake of the user
	 * @return found or newly created user
	 */
	public User findOrCreateByDiscordId(long discordId) {
		return findByDiscordId(discordId)
				.orElseGet(() -> userRepository.save(User.builder().discordId(discordId).build()));
	}

	/**
	 * Returns the user linked to the given Discord user
	 *
	 * @param discordId Discord snowflake of the user
	 * @return user linked to the given Discord user
	 * @throws ResourceNotFoundException if no user is linked to this Discord user
	 */
	public User findExistingByDiscordId(long discordId) {
		return findByDiscordId(discordId).orElseThrow(ResourceNotFoundException::new);
	}

	/**
	 * Returns the user associated with the given userId
	 *
	 * @param id to find user for
	 * @return user found by id or empty optional
	 */
	public Optional<User> find(long id) {
		return userRepository.findById(id);
	}

	/**
	 * Returns the user associated with the given userId
	 *
	 * @param id to find user for
	 * @return User found by id
	 * @throws ResourceNotFoundException if no user with this userId could be found
	 */
	public User findExisting(long id) {
		return find(id).orElseThrow(ResourceNotFoundException::new);
	}

	/**
	 * Return the currently {@link PermissionHelper#getPotentiallyLoggedInUserId() logged in user}
	 *
	 * @throws IllegalStateException if no one is logged in
	 * @see #getPotentialLoggedIn()
	 */
	public User getLoggedIn() {
		final Long loggedInUserId = getPotentiallyLoggedInUserId();
		if (loggedInUserId == null) {
			throw new IllegalStateException("Logged in user id is null"); //use getPotentiallyLoggedIn
		}
		return findExisting(loggedInUserId);
	}

	/**
	 * Finds the currently logged-in user or null if no user is logged in
	 *
	 * @see #getLoggedIn()
	 */
	public User getPotentialLoggedIn() {
		final Long loggedInUserId = getPotentiallyLoggedInUserId();
		if (loggedInUserId == null) {
			return null;
		}
		return findExisting(loggedInUserId);
	}

	/**
	 * Returns the user that marks blocked slots. Creates it if it doesn't exist yet
	 *
	 * @return user with the {@link User#DEFAULT_USER_ID}
	 */
	public User getDefaultUser() {
		return find(User.DEFAULT_USER_ID).orElseGet(() -> {
			userRepository.insertDefaultUser();
			return findExisting(User.DEFAULT_USER_ID);
		});
	}
}

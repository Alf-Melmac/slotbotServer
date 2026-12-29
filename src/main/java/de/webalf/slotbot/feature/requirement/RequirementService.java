package de.webalf.slotbot.feature.requirement;

import de.webalf.slotbot.exception.ForbiddenException;
import de.webalf.slotbot.exception.ResourceNotFoundException;
import de.webalf.slotbot.feature.requirement.model.Requirement;
import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.model.event.GuildUserDeleteEvent;
import de.webalf.slotbot.service.UserService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * @author Alf
 * @since 05.01.2025
 */
@Service
@Transactional
@RequiredArgsConstructor
public class RequirementService {
	private final RequirementRepository requirementRepository;
	private final UserService userService;

	private Requirement find(long id) {
		return requirementRepository.findById(id).orElseThrow(ResourceNotFoundException::new);
	}

	public Set<Requirement> find(Set<Long> ids) {
		return new HashSet<>(requirementRepository.findAllById(ids));
	}

	/**
	 * Fulfills the requirement with the given id for the currently logged-in user
	 *
	 * @throws ForbiddenException if the requirement is not member assignable
	 */
	void fulfillRequirement(long requirementId) {
		final Requirement requirement = find(requirementId);
		if (!requirement.isMemberAssignable()) {
			throw new ForbiddenException("Requirement is not member assignable");
		}
		final User user = userService.getLoggedIn();
		user.addFulfilledRequirement(requirement);
	}

	/**
	 * Fulfills the given requirement for the given user if fulfilled is true, removes it otherwise
	 *
	 * @param requirementId to fulfill
	 * @param userId        to fulfill requirement for
	 * @param fulfilled     new requirement fulfillment state
	 */
	void fulfillRequirement(long requirementId, long userId, boolean fulfilled) {
		fulfillRequirement(requirementId, userService.findExisting(userId), fulfilled);
	}

	/**
	 * Fulfills the given requirement for the given user if fulfilled is true, removes it otherwise
	 *
	 * @param requirementId to fulfill
	 * @param user          to fulfill requirement for
	 * @param fulfilled     new requirement fulfillment state
	 */
	public void fulfillRequirement(long requirementId, @NonNull User user, boolean fulfilled) {
		final Requirement requirement = find(requirementId);
		if (fulfilled) {
			user.addFulfilledRequirement(requirement);
		} else {
			user.removeFulfilledRequirement(requirement);
		}
	}

	@EventListener
	@Async
	public void onGuildUserDeleteEvent(@NonNull GuildUserDeleteEvent event) {
		final User user = userService.findExisting(event.userId());
		user.getFulfilledRequirements()
				.removeIf(requirement -> {
					final Guild guild = requirement.getRequirementList().getGuild();
					return guild != null && guild.getId() == event.guildId();
				});
	}
}

package de.webalf.slotbot.model;

import de.webalf.slotbot.feature.requirement.model.Requirement;
import de.webalf.slotbot.feature.requirement.model.RequirementList;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.ColumnDefault;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author Alf
 * @since 06.09.2020
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "slotbot_user", uniqueConstraints = {
		@UniqueConstraint(columnNames = {"id"}),
		@UniqueConstraint(columnNames = {"discord_id"}, name = "user_discord_id_unique"),
		@UniqueConstraint(columnNames = {"user_steam_id"}, name = "steam_id_unique")})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
@SuperBuilder
public class User extends AbstractDiscordLinkable {
	@Column(name = "user_steam_id")
	private Long steamId64;

	@Column(name = "user_external_calendar", nullable = false)
	@ColumnDefault("false")
	@Builder.Default
	private boolean externalCalendarIntegrationActive = false;

	@OneToMany(mappedBy = "user")
	@Builder.Default
	private Set<GuildUser> guilds = new HashSet<>();

	@OneToMany(mappedBy = "user")
	@Builder.Default
	private Set<GlobalRole> globalRoles = new HashSet<>();

	@ManyToMany
	@JoinTable(name = "user_fulfilled_requirement",
			joinColumns = @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "user_fk")),
			inverseJoinColumns = @JoinColumn(name = "requirement_id", foreignKey = @ForeignKey(name = "requirement_fk")))
	@Builder.Default
	private Set<Requirement> fulfilledRequirements = new HashSet<>();

	/**
	 * Id of the user that marks blocked slots
	 */
	public static final long DEFAULT_USER_ID = 11111;

	public boolean isDefaultUser() {
		return getId() == DEFAULT_USER_ID;
	}

	/**
	 * Checks if user is part of given guild. If guild is <code>null</code>, <code>true</code> is returned
	 *
	 * @param guild to check membership for
	 * @return true if no guild was given or user is part of the guild
	 */
	public boolean partOfGuild(Guild guild) {
		if (guild == null) {
			return true;
		}
		return guilds.stream()
				.map(GuildUser::getGuild)
				.anyMatch(userGuild -> userGuild.equals(guild));
	}

	public void addFulfilledRequirement(@NonNull Requirement requirement) {
		getFulfilledRequirements().add(requirement);
	}

	public void removeFulfilledRequirement(@NonNull Requirement requirement) {
		getFulfilledRequirements().remove(requirement);
	}

	public boolean fulfillsRequirement(@NonNull Requirement requirement) {
		return getFulfilledRequirements().contains(requirement);
	}

	/**
	 * Returns all requirements that are not fulfilled by the user
	 *
	 * @param requirements to check
	 * @return all requirements that are not fulfilled by the user
	 */
	public Set<Requirement> getNotFulfilledRequirements(Set<Requirement> requirements) {
		return requirements.stream()
				.filter(requirement -> !fulfillsRequirement(requirement))
				.collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * Removes the given requirement list from the list of requirements
	 *
	 * @param requirementList to remove
	 */
	public void removeRequirementList(RequirementList requirementList) {
		fulfilledRequirements.removeIf(requirement -> requirement.getRequirementList().equals(requirementList));
	}
}

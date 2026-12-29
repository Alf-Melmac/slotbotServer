package de.webalf.slotbot.repository;

import de.webalf.slotbot.model.Guild;
import de.webalf.slotbot.model.GuildUser;
import de.webalf.slotbot.model.GuildUserId;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.util.permissions.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * @author Alf
 * @since 18.01.2023
 */
@Repository
public interface GuildUsersRepository extends JpaRepository<GuildUser, GuildUserId> {
	@EntityGraph(attributePaths = "user")
	Page<GuildUser> findByGuild(Guild guild, Pageable pageable);

	Set<GuildUser> findByIdUserId(long userId);

	Optional<GuildUser> findByGuildAndUser(Guild guild, User user);

	@Query("SELECT g.user.discordId FROM GuildUser g WHERE g.guild = :guild AND g.role = :role AND g.user.discordId IS NOT NULL")
	Set<Long> findDiscordUserIdsByGuildAndRole(@Param("guild") Guild guild, @Param("role") Role role);

	List<GuildUser> deleteById_GuildIdAndUser_DiscordId(long guildId, long discordUserId);

	List<GuildUser> deleteByGuildAndUser_DiscordIdNotNullAndUser_DiscordIdNotIn(Guild guild, Set<Long> discordUserIds);

	List<GuildUser> deleteByGuildAndUser_DiscordIdNotNullAndUser_DiscordIdNotInAndRoleNot(Guild guild, Set<Long> discordUserIds, Role role);

	void deleteById_UserId(long userId);
}

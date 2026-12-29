package de.webalf.slotbot.util.bot;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.UserSnowflake;

/**
 * @author Alf
 * @since 11.01.2021
 */
@UtilityClass
public final class MentionUtils {
	/**
	 * @param channelId to mention
	 * @return string that is a mention inside discord
	 */
	public static String getChannelAsMention(long channelId) {
		return "<#" + channelId + ">";
	}

	/**
	 * @param discordUserId to mention
	 * @return string that is a mention inside discord
	 */
	public static String getUserAsMention(long discordUserId) {
		return UserSnowflake.fromId(discordUserId).getAsMention();
	}
}

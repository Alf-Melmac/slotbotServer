package de.webalf.slotbot.util.bot;

import de.webalf.slotbot.model.User;
import de.webalf.slotbot.service.bot.BotService;
import jakarta.validation.constraints.NotBlank;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponent;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Function;

import static net.dv8tion.jda.api.requests.ErrorResponse.CANNOT_SEND_TO_USER;

/**
 * Util service to work with {@link Message}s in {@link PrivateChannel}s
 *
 * @author Alf
 * @since 02.01.2021
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DirectMessageHelper {
	private final BotService botService;

	/**
	 * Sends the given message to the given user. Users without a discord id can't be reached and are skipped
	 *
	 * @param user        to send private message to
	 * @param messageText text to send
	 */
	public void sendDmToRecipient(@NonNull User user, @NotBlank String messageText) {
		final Long discordUserId = user.getDiscordId();
		if (discordUserId == null) {
			log.debug("Not sending DM to user {}, they have no discord id", user.getId());
			return;
		}
		sendDmToRecipient(discordUserId, messageText);
	}

	/**
	 * Sends the given message to the given user
	 *
	 * @param discordUserId discord id of the user to send private message to
	 * @param messageText   text to send
	 * @param components    components to add to the message in a single action row
	 */
	public void sendDmToRecipient(long discordUserId, @NotBlank String messageText, ActionRowChildComponent... components) {
		inPrivateChannel(discordUserId, channel -> channel.sendMessage(buildMessage(messageText, components)));
	}

	/**
	 * Sends the given message to the given user
	 *
	 * @param discordUserId discord id of the user to send private message to
	 * @param messageText   text to send
	 * @param success       action to execute on success
	 * @param failure       action to execute on failure, also if the private channel can't be opened
	 * @param components    components to add to the message in a single action row
	 */
	public void sendDmToRecipient(long discordUserId, @NotBlank String messageText, Consumer<Message> success, Consumer<? super Throwable> failure, ActionRowChildComponent... components) {
		inPrivateChannel(discordUserId, channel -> channel.sendMessage(buildMessage(messageText, components)), success, failure);
	}

	/**
	 * Constructs a message with the given text and components in an action row
	 *
	 * @param messageText text to add
	 * @param components  components to add in a single action row
	 * @return complete message
	 */
	private static MessageCreateData buildMessage(@NotBlank String messageText, ActionRowChildComponent... components) {
		final MessageCreateBuilder builder = new MessageCreateBuilder().setContent(messageText);
		if (components.length > 0) {
			builder.addComponents(ActionRow.of(Arrays.asList(components)));
		}
		return builder.build();
	}

	/**
	 * Edits the given message in the private channel of the given user. Replaces the message and removes all components.
	 *
	 * @param discordUserId discord id of the recipient
	 * @param messageId     id of the message to edit
	 * @param messageText   new text content
	 */
	public void editDmOfRecipientAndRemoveComponents(long discordUserId, long messageId, @NotBlank String messageText) {
		inPrivateChannel(discordUserId, channel -> channel
				.editMessageComponentsById(messageId)
				.flatMap(message -> message.editMessage(messageText)));
	}

	/**
	 * Removes the given message from the private channel of the given user
	 *
	 * @param discordUserId discord id of the recipient
	 * @param messageId     id of the message to delete
	 */
	public void deleteDmOfRecipient(long discordUserId, long messageId) {
		inPrivateChannel(discordUserId, channel -> channel.deleteMessageById(messageId));
	}

	/**
	 * Executes the given action in the private channel of the given user
	 *
	 * @param discordUserId discord id of the recipient
	 * @param action        action to execute in the private channel
	 */
	private <T> void inPrivateChannel(long discordUserId, Function<PrivateChannel, RestAction<T>> action) {
		inPrivateChannel(discordUserId, action, null, null);
	}

	/**
	 * Executes the given action in the private channel of the given user
	 *
	 * @param discordUserId discord id of the recipient
	 * @param action        action to execute in the private channel
	 * @param success       action to execute on success
	 * @param failure       action to execute on failure, also if the private channel can't be opened
	 */
	private <T> void inPrivateChannel(long discordUserId, Function<PrivateChannel, RestAction<T>> action, Consumer<T> success, Consumer<? super Throwable> failure) {
		final JDA jda = botService.getJda();
		if (jda.getSelfUser().getId().equals(Long.toString(discordUserId))) {
			return; //Don't open a private channel with the bot
		}
		final Consumer<? super Throwable> onFailure = failure != null ? failure : fail -> dmFailure(discordUserId, fail);
		jda.openPrivateChannelById(discordUserId)
				.flatMap(action)
				.queue(success, onFailure);
	}

	private static void dmFailure(long discordUserId, Throwable fail) {
		if (fail instanceof ErrorResponseException ex && ex.getErrorResponse() == CANNOT_SEND_TO_USER) {
			log.warn("Couldn't send DM to {}. Probably the user prevents receiving messages from the bot.", discordUserId);
		} else {
			log.warn("Couldn't send DM to {}", discordUserId, fail);
		}
	}
}

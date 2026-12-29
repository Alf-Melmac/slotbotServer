package de.webalf.slotbot.service;

import de.webalf.slotbot.exception.ResourceNotFoundException;
import de.webalf.slotbot.model.User;
import de.webalf.slotbot.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * @author Alf
 * @since 28.12.2026
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
	private static final long USER_ID = 12345;
	private static final long DISCORD_ID = 123456789012345678L;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private UserService sut;

	//findOrCreateByDiscordId
	@Test
	void findOrCreateByDiscordIdReturnsExistingUser() {
		final User existing = User.builder().id(USER_ID).discordId(DISCORD_ID).build();
		when(userRepository.findByDiscordId(DISCORD_ID)).thenReturn(Optional.of(existing));

		assertSame(existing, sut.findOrCreateByDiscordId(DISCORD_ID));
		verify(userRepository, never()).save(any());
	}

	@Test
	void findOrCreateByDiscordIdCreatesUserWithoutUsingDiscordIdAsId() {
		when(userRepository.findByDiscordId(DISCORD_ID)).thenReturn(Optional.empty());
		when(userRepository.save(any(User.class))).thenAnswer(returnsFirstArg());

		final User created = sut.findOrCreateByDiscordId(DISCORD_ID);

		final ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(saved.capture());
		assertThat(saved.getValue())
				.extracting(User::getId, User::getDiscordId)
				.containsExactly(0L, DISCORD_ID); // Id gets generated
		assertSame(saved.getValue(), created);
	}

	//findExisting
	@Test
	void findExistingFindsByUserId() {
		final User existing = User.builder().id(USER_ID).discordId(DISCORD_ID).build();
		when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existing));

		assertSame(existing, sut.findExisting(USER_ID));
	}

	@Test
	void findExistingThrowsForUnknownUser() {
		when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> sut.findExisting(USER_ID));
		verify(userRepository, never()).save(any());
	}

	//getDefaultUser
	@Test
	void getDefaultUserReturnsExistingUser() {
		final User defaultUser = User.builder().id(User.DEFAULT_USER_ID).build();
		when(userRepository.findById(User.DEFAULT_USER_ID)).thenReturn(Optional.of(defaultUser));

		assertSame(defaultUser, sut.getDefaultUser());
		verify(userRepository, never()).insertDefaultUser();
	}

	@Test
	void getDefaultUserInsertsMissingUser() {
		final User defaultUser = User.builder().id(User.DEFAULT_USER_ID).build();
		when(userRepository.findById(User.DEFAULT_USER_ID)).thenReturn(Optional.empty()).thenReturn(Optional.of(defaultUser));

		assertSame(defaultUser, sut.getDefaultUser());
		verify(userRepository).insertDefaultUser();
		verify(userRepository, never()).save(any());
	}
}

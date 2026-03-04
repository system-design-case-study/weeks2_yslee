package com.example.nearbyfriendsapi.domain.friendship;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FriendshipServiceTest {

    @Mock
    private FriendshipRepository friendshipRepository;

    private FriendshipService friendshipService;

    @BeforeEach
    void setUp() {
        friendshipService = new FriendshipService(friendshipRepository);
    }

    @Test
    void getFriendIds_returnsFriendIdList() {
        when(friendshipRepository.findFriendIdsByUserId(1L)).thenReturn(List.of(2L, 3L));

        List<Long> result = friendshipService.getFriendIds(1L);

        assertThat(result).containsExactly(2L, 3L);
    }

    @Test
    void addFriend_createsBidirectionalRelationship() {
        when(friendshipRepository.existsByUserIdAndFriendId(1L, 2L)).thenReturn(false);

        friendshipService.addFriend(1L, 2L);

        verify(friendshipRepository, times(2)).save(any(Friendship.class));
    }

    @Test
    void addFriend_throwsWhenAlreadyFriends() {
        when(friendshipRepository.existsByUserIdAndFriendId(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> friendshipService.addFriend(1L, 2L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Already friends");
    }

    @Test
    void addFriend_throwsWhenAddingSelf() {
        assertThatThrownBy(() -> friendshipService.addFriend(1L, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot add yourself as a friend");
    }

    @Test
    void removeFriend_deletesBidirectionalRelationship() {
        friendshipService.removeFriend(1L, 2L);

        verify(friendshipRepository).deleteByUserIdAndFriendId(1L, 2L);
        verify(friendshipRepository).deleteByUserIdAndFriendId(2L, 1L);
    }
}

package com.example.nearbyfriendsapi.domain.friendship;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    List<Friendship> findByUserId(Long userId);

    boolean existsByUserIdAndFriendId(Long userId, Long friendId);

    void deleteByUserIdAndFriendId(Long userId, Long friendId);

    @Query("SELECT f.friendId FROM Friendship f WHERE f.userId = :userId")
    List<Long> findFriendIdsByUserId(Long userId);
}

package com.example.nearbyfriendsapi.domain.friendship;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/friends")
public class FriendshipController {

    private final FriendshipService friendshipService;

    public FriendshipController(FriendshipService friendshipService) {
        this.friendshipService = friendshipService;
    }

    @GetMapping
    public ResponseEntity<List<Long>> getFriends(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(friendshipService.getFriendIds(userId));
    }

    @PostMapping("/{friendId}")
    public ResponseEntity<Void> addFriend(@RequestHeader("X-User-Id") Long userId,
                                          @PathVariable Long friendId) {
        friendshipService.addFriend(userId, friendId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{friendId}")
    public ResponseEntity<Void> removeFriend(@RequestHeader("X-User-Id") Long userId,
                                             @PathVariable Long friendId) {
        friendshipService.removeFriend(userId, friendId);
        return ResponseEntity.noContent().build();
    }
}

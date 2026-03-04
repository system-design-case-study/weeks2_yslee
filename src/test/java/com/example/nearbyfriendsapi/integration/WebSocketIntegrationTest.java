package com.example.nearbyfriendsapi.integration;

import com.example.nearbyfriendsapi.websocket.dto.LocationUpdateMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        stompClient = new WebSocketStompClient(
                new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient())))
        );
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
    }

    @Test
    void connectAndSendLocation_receivesNearbyFriendsInit() throws Exception {
        CompletableFuture<Map> initResponse = new CompletableFuture<>();

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("X-User-Id", "1");

        StompSession session = stompClient.connectAsync(
                "ws://localhost:" + port + "/ws/nearby-friends",
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        session.subscribe("/user/queue/nearby-friends.init", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                initResponse.complete((Map) payload);
            }
        });

        Thread.sleep(500);

        session.send("/app/location.update",
                new LocationUpdateMessage(37.5665, 126.9780, System.currentTimeMillis()));

        Map result = initResponse.get(5, TimeUnit.SECONDS);
        assertThat(result).containsKey("friends");

        session.disconnect();
    }

    @Test
    void twoUsersNearby_receiveRealtimeUpdates() throws Exception {
        CompletableFuture<Map> user1Init = new CompletableFuture<>();
        CompletableFuture<Map> user1Update = new CompletableFuture<>();
        CompletableFuture<Map> user2Init = new CompletableFuture<>();

        // User 1 connects and subscribes
        StompHeaders headers1 = new StompHeaders();
        headers1.add("X-User-Id", "1");
        StompSession session1 = stompClient.connectAsync(
                "ws://localhost:" + port + "/ws/nearby-friends",
                new WebSocketHttpHeaders(), headers1,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        session1.subscribe("/user/queue/nearby-friends.init", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) { return Map.class; }
            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                user1Init.complete((Map) payload);
            }
        });

        session1.subscribe("/user/queue/nearby-friends.update", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) { return Map.class; }
            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                user1Update.complete((Map) payload);
            }
        });

        Thread.sleep(500);

        // User 1 sends location (Seoul City Hall)
        session1.send("/app/location.update",
                new LocationUpdateMessage(37.5665, 126.9780, System.currentTimeMillis()));

        user1Init.get(5, TimeUnit.SECONDS);

        // Small delay to ensure Redis Pub/Sub subscription is fully established
        Thread.sleep(1000);

        // User 2 connects and subscribes
        StompHeaders headers2 = new StompHeaders();
        headers2.add("X-User-Id", "2");
        StompSession session2 = stompClient.connectAsync(
                "ws://localhost:" + port + "/ws/nearby-friends",
                new WebSocketHttpHeaders(), headers2,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        session2.subscribe("/user/queue/nearby-friends.init", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) { return Map.class; }
            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                user2Init.complete((Map) payload);
            }
        });

        Thread.sleep(500);

        // User 2 sends location nearby (~800m from user1)
        session2.send("/app/location.update",
                new LocationUpdateMessage(37.5729, 126.9768, System.currentTimeMillis()));

        user2Init.get(5, TimeUnit.SECONDS);

        // User 1 should receive real-time update about user 2 via Redis Pub/Sub
        Map update = user1Update.get(10, TimeUnit.SECONDS);
        assertThat(update).containsKey("userId");
        assertThat(((Number) update.get("userId")).longValue()).isEqualTo(2L);

        session1.disconnect();
        session2.disconnect();
    }
}

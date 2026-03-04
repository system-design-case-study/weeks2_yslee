INSERT INTO users (id, username) VALUES (1, 'user1');
INSERT INTO users (id, username) VALUES (2, 'user2');
INSERT INTO users (id, username) VALUES (3, 'user3');

INSERT INTO friendships (user_id, friend_id) VALUES (1, 2);
INSERT INTO friendships (user_id, friend_id) VALUES (2, 1);
INSERT INTO friendships (user_id, friend_id) VALUES (1, 3);
INSERT INTO friendships (user_id, friend_id) VALUES (3, 1);

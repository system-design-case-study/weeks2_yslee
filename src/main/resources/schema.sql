CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE friendships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    friend_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_friendship_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_friendship_friend FOREIGN KEY (friend_id) REFERENCES users(id),
    CONSTRAINT uk_friendship UNIQUE (user_id, friend_id)
);

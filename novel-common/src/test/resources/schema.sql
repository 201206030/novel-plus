-- 集成测试专用最小 schema（H2 兼容语法），仅覆盖被 MybatisIntegrationTest 使用的表。
DROP TABLE IF EXISTS author_code;
CREATE TABLE author_code (
    id BIGINT PRIMARY KEY,
    invite_code VARCHAR(100),
    validity_time TIMESTAMP,
    is_use TINYINT DEFAULT 0,
    create_time TIMESTAMP,
    create_user_id BIGINT
);

DROP TABLE IF EXISTS friend_link;
CREATE TABLE friend_link (
    id INT PRIMARY KEY,
    link_name VARCHAR(50),
    link_url VARCHAR(100),
    sort TINYINT,
    is_open TINYINT,
    create_user_id BIGINT,
    create_time TIMESTAMP,
    update_user_id BIGINT,
    update_time TIMESTAMP
);

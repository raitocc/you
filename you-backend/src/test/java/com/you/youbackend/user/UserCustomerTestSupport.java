package com.you.youbackend.user;

import com.github.f4b6a3.uuid.UuidCreator;
import com.you.youbackend.CustomerTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.node.ObjectNode;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** 用户客户测试使用的账号、资料、媒体和同行夹具。 */
abstract class UserCustomerTestSupport extends CustomerTestSupport {
    static final String CREATED_AT = "2026-11-20T10:00:00Z";

    private static final PasswordEncoder PASSWORD_ENCODER = new Pbkdf2PasswordEncoder(
            "", 16, 600_000, Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    private static final String DEFAULT_HASH = PASSWORD_ENCODER.encode("unused");
    private static final String AAAA_HASH = PASSWORD_ENCODER.encode("aaaa1111");
    private static final String BBBB_HASH = PASSWORD_ENCODER.encode("bbbb1111");

    UUID a;
    UUID b;
    UUID c;
    UUID d;

    /**
     * 【在每个测试之前】：独立准备已注册用户 A、B、C、D。
     */
    @BeforeEach
    void createUsers() {
        a = newId();
        b = newId();
        c = newId();
        d = newId();
        insertUser(a, "customer-a", DEFAULT_HASH, "A", null);
        insertUser(b, "customer-b", DEFAULT_HASH, "B", null);
        insertUser(c, "customer-c", DEFAULT_HASH, "C", null);
        insertUser(d, "customer-d", DEFAULT_HASH, "D", null);
    }

    /**
     * 【在每个测试之后】：清理本测试类专用数据库内的夹具和已提交写入。
     */
    @AfterEach
    void cleanDatabase() {
        for (String table : new String[]{
                "notification", "user_inbox", "circle_share", "album_moment", "moment_image", "moment_tag",
                "moment", "album", "circle_member", "circle", "gathering_member", "gathering", "media_file", "app_user"
        }) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    /**
     * 【辅助方法】：把测试用户更新为指定账号资料。
     */
    void user(UUID id, String username, String password, String nickname, UUID avatar) {
        int updated = jdbc.update("""
                UPDATE app_user
                SET username = ?, password_hash = ?, nickname = ?, avatar_file_id = ?, updated_at = UTC_TIMESTAMP(3)
                WHERE id = ?
                """, username, passwordHash(password), nickname,
                avatar == null ? null : bytes(avatar), bytes(id));
        if (updated == 0) {
            insertUser(id, username, passwordHash(password), nickname, avatar);
        }
    }

    /**
     * 【辅助方法】：把测试用户更新为无头像的指定账号资料。
     */
    void user(UUID id, String username, String password, String nickname) {
        user(id, username, password, nickname, null);
    }

    /**
     * 【辅助方法】：公开注册接口。
     */
    ResultActions register(String username, String password, String nickname) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("username", username)
                .put("password", password)
                .put("nickname", nickname);
        return request(null, post("/auth/register").servletPath("/auth/register"), body);
    }

    /**
     * 【辅助方法】：公开登录接口。
     */
    ResultActions login(String username, String password) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("username", username)
                .put("password", password);
        return request(null, post("/auth/login").servletPath("/auth/login"), body);
    }

    /**
     * 【辅助方法】：读取本人资料的原始响应。
     */
    ResultActions currentUser(UUID user) throws Exception {
        return request(user, get("/users/me"));
    }

    /**
     * 【辅助方法】：携带指定令牌读取本人资料。
     */
    ResultActions currentUserWithToken(String token) throws Exception {
        return withToken(token, get("/users/me"));
    }

    /**
     * 【辅助方法】：读取本人资料，断言成功。
     */
    ResultActions browseCurrentUser(UUID user) throws Exception {
        return success(currentUser(user));
    }

    /**
     * 【辅助方法】：携带指定令牌读取本人资料，断言成功。
     */
    ResultActions browseCurrentUserWithToken(String token) throws Exception {
        return success(currentUserWithToken(token));
    }

    /**
     * 【辅助方法】：全量更新本人昵称和头像。
     */
    ResultActions updateProfile(UUID user, String nickname, UUID avatar) throws Exception {
        ObjectNode body = json.createObjectNode().put("nickname", nickname);
        if (avatar == null) {
            body.putNull("avatarFileId");
        } else {
            body.put("avatarFileId", avatar.toString());
        }
        return request(user, put("/users/me"), body);
    }

    /**
     * 【辅助方法】：携带指定令牌退出登录。
     */
    ResultActions logout(String token) throws Exception {
        return withToken(token, post("/auth/logout"));
    }

    /**
     * 【辅助方法】：读取同行成员列表。
     */
    ResultActions browseGatheringMembers(UUID user, UUID gathering) throws Exception {
        return success(request(user, get("/gatherings/{id}/members", gathering)));
    }

    /**
     * 【辅助方法】：插入已就绪的图片。
     */
    UUID image(UUID owner) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO media_file (id, owner_user_id, storage_key, mime_type, byte_size, created_at, updated_at)
                VALUES (?, ?, ?, 'image/jpeg', 12, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), bytes(owner), "customer-user/" + id + ".jpg");
        return id;
    }

    /**
     * 【辅助方法】：插入不可用的文件。
     */
    UUID failedImage(UUID owner) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO media_file (id, owner_user_id, storage_key, mime_type, byte_size, created_at, updated_at)
                VALUES (?, ?, ?, 'text/plain', 12, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), bytes(owner), "customer-user/" + id + ".txt");
        return id;
    }

    /**
     * 【辅助方法】：预置包含创建者的同行及有效成员。
     */
    UUID gathering(UUID creator, UUID... members) {
        UUID id = newId();
        LocalDateTime time = utc(CREATED_AT);
        jdbc.update("""
                INSERT INTO gathering (id, created_at, updated_at, creator_user_id, name, description,
                                       status, invite_enabled, invite_code, deleted_at)
                VALUES (?, ?, ?, ?, '测试同行', NULL, 1, 1, ?, NULL)
                """, bytes(id), time, time, bytes(creator), defaultCode(id));
        insertMember(id, creator, time);
        for (int index = 0; index < members.length; index++) {
            if (!members[index].equals(creator)) {
                insertMember(id, members[index], time.plusSeconds(index + 1));
            }
        }
        return id;
    }

    /**
     * 【辅助方法】：生成用于测试夹具的 UUIDv7。
     */
    UUID newId() {
        return UuidCreator.getTimeOrderedEpoch();
    }

    /**
     * 【辅助方法】：按密码选择预编码散列。
     */
    private String passwordHash(String password) {
        return switch (password) {
            case "aaaa1111" -> AAAA_HASH;
            case "bbbb1111" -> BBBB_HASH;
            default -> PASSWORD_ENCODER.encode(password);
        };
    }

    /**
     * 【辅助方法】：插入一行测试用户。
     */
    private void insertUser(UUID id, String username, String passwordHash, String nickname, UUID avatar) {
        jdbc.update("""
                INSERT INTO app_user (id, username, password_hash, nickname, avatar_file_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), username, passwordHash, nickname,
                avatar == null ? null : bytes(avatar));
    }

    /**
     * 【辅助方法】：插入一行有效同行成员关系。
     */
    private void insertMember(UUID gathering, UUID user, LocalDateTime joinedAt) {
        jdbc.update("""
                INSERT INTO gathering_member (id, created_at, updated_at, gathering_id, user_id, deleted_at)
                VALUES (?, ?, ?, ?, ?, NULL)
                """, bytes(newId()), joinedAt, joinedAt, bytes(gathering), bytes(user));
    }

    /**
     * 【辅助方法】：携带指定 Bearer 令牌发送请求。
     */
    private ResultActions withToken(String token, MockHttpServletRequestBuilder builder) throws Exception {
        return request(null, builder.header(AUTHORIZATION, "Bearer " + token));
    }

    /**
     * 【辅助方法】：根据 UUID 生成默认邀请码。
     */
    private static String defaultCode(UUID id) {
        return id.toString().replace("-", "").substring(16);
    }

    /**
     * 【辅助方法】：将时间转换为 UTC 数据库时间。
     */
    private static LocalDateTime utc(String time) {
        return LocalDateTime.ofInstant(Instant.parse(time), ZoneOffset.UTC);
    }

    /**
     * 【辅助方法】：将 UUID 转换为 16 字节数组。
     */
    private static byte[] bytes(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }
}

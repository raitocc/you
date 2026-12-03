package com.you.youbackend.album;

import com.github.f4b6a3.uuid.UuidCreator;
import com.you.youbackend.CustomerTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 时光客户测试使用的业务夹具和查询操作。 */
abstract class AlbumCustomerTestSupport extends CustomerTestSupport {
    static final String MEMORY_TIME = "2026-11-20T10:00:00Z";
    static final String CREATED_AT = "2026-11-21T10:00:00Z";
    static final String SHARED_AT = "2026-11-21T10:00:00Z";

    UUID a;
    UUID b;
    UUID c;
    UUID d;

    /**
     * 【在每个测试之前】：独立准备已注册用户 A、B、C、D。
     */
    @BeforeEach
    void createUsers() {
        a = user("A");
        b = user("B");
        c = user("C");
        d = user("D");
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
     * 【辅助方法】：以指定用户身份创建时光，并返回原始响应。
     */
    ResultActions createAlbum(UUID user, String name, String description, UUID cover, UUID... moments) throws Exception {
        return request(user, post("/albums"), albumBody(name, description, cover, moments));
    }

    /**
     * 【辅助方法】：以指定用户身份创建时光，提交自定义请求体。
     */
    ResultActions createAlbum(UUID user, ObjectNode body) throws Exception {
        return request(user, post("/albums"), body);
    }

    /**
     * 【辅助方法】：以指定用户身份全量修改时光信息。
     */
    ResultActions updateAlbum(UUID user, UUID album, String name, String description, UUID cover) throws Exception {
        return request(user, put("/albums/{id}", album), albumBody(name, description, cover));
    }

    /**
     * 【辅助方法】：以指定用户身份提交自定义的时光修改请求体。
     */
    ResultActions updateAlbum(UUID user, UUID album, ObjectNode body) throws Exception {
        return request(user, put("/albums/{id}", album), body);
    }

    /**
     * 【辅助方法】：以指定用户身份向时光批量加入瞬间。
     */
    ResultActions addAlbumMoments(UUID user, UUID album, UUID... moments) throws Exception {
        return request(user, post("/albums/{id}/moments", album), momentIdsBody(moments));
    }

    /**
     * 【辅助方法】：以指定用户身份从时光批量移出瞬间。
     */
    ResultActions removeAlbumMoments(UUID user, UUID album, UUID... moments) throws Exception {
        return request(user, post("/albums/{id}/moments/remove", album), momentIdsBody(moments));
    }

    /**
     * 【辅助方法】：以指定用户身份删除时光。
     */
    ResultActions deleteAlbum(UUID user, UUID album) throws Exception {
        return request(user, delete("/albums/{id}", album));
    }

    /**
     * 【辅助方法】：读取本人时光列表。
     */
    ResultActions browseAlbums(UUID user) throws Exception {
        return success(albums(user));
    }

    /**
     * 【辅助方法】：按游标读取本人时光列表。
     */
    ResultActions browseAlbums(UUID user, int limit, JsonNode cursor) throws Exception {
        var builder = get("/albums").param("limit", String.valueOf(limit));
        addAlbumCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：读取时光详情。
     */
    ResultActions browseAlbumDetail(UUID user, UUID album) throws Exception {
        return success(albumDetail(user, album));
    }

    /**
     * 【辅助方法】：读取时光线。
     */
    ResultActions browseAlbumMoments(UUID user, UUID album) throws Exception {
        return success(albumMoments(user, album));
    }

    /**
     * 【辅助方法】：按游标读取时光线。
     */
    ResultActions browseAlbumMoments(UUID user, UUID album, int limit, JsonNode cursor) throws Exception {
        var builder = get("/albums/{id}/moments", album).param("limit", String.valueOf(limit));
        addMomentCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：读取本人瞬间流，用于验证移出时光不影响原瞬间。
     */
    ResultActions browseYours(UUID user) throws Exception {
        return success(request(user, get("/moments/yours")));
    }

    /**
     * 【辅助方法】：读取圈内分享列表。
     */
    ResultActions browseCircleShares(UUID user, UUID circle) throws Exception {
        return success(request(user, get("/circles/{id}/shares", circle)));
    }

    /**
     * 【辅助方法】：读取“与你有关”信息流。
     */
    ResultActions browseRelated(UUID user) throws Exception {
        return success(request(user, get("/moments/related")));
    }

    /**
     * 【辅助方法】：以指定用户身份删除瞬间，用于验证删除后的时光可见性。
     */
    ResultActions deleteMoment(UUID user, UUID moment) throws Exception {
        return success(request(user, delete("/moments/{id}", moment)));
    }

    /**
     * 【辅助方法】：检查创建时光返回 201 和成功业务码。
     */
    ResultActions created(ResultActions response) throws Exception {
        return response.andExpectAll(status().isCreated(), jsonPath("$.code").value("SUCCESS"));
    }

    /**
     * 【辅助方法】：从成功响应中取出时光 ID。
     */
    UUID albumId(ResultActions response) throws Exception {
        return UUID.fromString(data(response).path("id").asText());
    }

    /**
     * 【辅助方法】：预置纯文字瞬间，使用默认记忆时间和发布时间。
     */
    UUID moment(UUID author, String body) {
        return moment(author, body, MEMORY_TIME, CREATED_AT, false);
    }

    /**
     * 【辅助方法】：按指定记忆时间预置纯文字瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime) {
        return moment(author, body, memoryTime, CREATED_AT, false);
    }

    /**
     * 【辅助方法】：按指定时间、状态插入瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime, String createdAt, boolean deleted) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO moment (id, author_user_id, body, memory_time, created_at, updated_at, deleted_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, bytes(id), bytes(author), body, utc(memoryTime), utc(createdAt), utc(createdAt),
                deleted ? utc(createdAt) : null);
        return id;
    }

    /**
     * 【辅助方法】：插入归指定用户所有的已就绪图片。
     */
    UUID image(UUID owner) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO media_file (id, owner_user_id, storage_key, mime_type, byte_size, created_at, updated_at)
                VALUES (?, ?, ?, 'image/jpeg', 12, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), bytes(owner), "customer-test/" + id + ".jpg");
        return id;
    }

    /**
     * 【辅助方法】：插入不可用于封面的文件。
     */
    UUID failedImage(UUID owner) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO media_file (id, owner_user_id, storage_key, mime_type, byte_size, created_at, updated_at)
                VALUES (?, ?, ?, 'text/plain', 12, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), bytes(owner), "customer-test/" + id + ".txt");
        return id;
    }

    /**
     * 【辅助方法】：预置不含封面和介绍的时光。
     */
    UUID album(UUID owner, String name, UUID... moments) {
        return album(owner, name, null, null, CREATED_AT, false, moments);
    }

    /**
     * 【辅助方法】：预置带介绍和封面的时光。
     */
    UUID album(UUID owner, String name, String description, UUID cover, UUID... moments) {
        return album(owner, name, description, cover, CREATED_AT, false, moments);
    }

    /**
     * 【辅助方法】：按指定创建时间和状态预置时光及其瞬间关联。
     */
    UUID album(UUID owner, String name, String description, UUID cover, String createdAt,
               boolean deleted, UUID... moments) {
        UUID id = newId();
        LocalDateTime time = utc(createdAt);
        jdbc.update("""
                INSERT INTO album (id, created_at, updated_at, owner_user_id, name, description,
                                   organize_mode, cover_file_id, deleted_at)
                VALUES (?, ?, ?, ?, ?, ?, 'manual', ?, ?)
                """, bytes(id), time, time, bytes(owner), name, description,
                cover == null ? null : bytes(cover), deleted ? time : null);
        for (UUID moment : moments) {
            jdbc.update("""
                    INSERT INTO album_moment (id, created_at, updated_at, album_id, moment_id, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, bytes(newId()), time, time, bytes(id), bytes(moment), deleted ? time : null);
        }
        return id;
    }

    /**
     * 【辅助方法】：预置有效的圈子及成员。
     */
    UUID circle(UUID owner, UUID... members) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO circle (id, creator_user_id, name, invite_code, created_at, updated_at)
                VALUES (?, ?, '测试圈子', ?, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), bytes(owner), inviteCode(id));
        for (UUID member : members) {
            jdbc.update("""
                    INSERT INTO circle_member (id, circle_id, user_id, created_at, updated_at)
                    VALUES (?, ?, ?, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                    """, bytes(newId()), bytes(id), bytes(member));
        }
        return id;
    }

    /**
     * 【辅助方法】：预置圈子分享及接收者的信箱记录。
     */
    UUID circleShare(UUID circle, UUID actor, String type, UUID object, String sharedAt, UUID recipient) {
        UUID id = newId();
        LocalDateTime time = utc(sharedAt);
        jdbc.update("""
                INSERT INTO circle_share (id, circle_id, sharer_user_id, object_type, object_id,
                                          shared_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, bytes(id), bytes(circle), bytes(actor), type, bytes(object), time, time, time);
        if (recipient != null) {
            jdbc.update("""
                    INSERT INTO user_inbox (id, recipient_user_id, actor_user_id, source_type, source_id,
                                            object_type, object_id, shared_at, share_id, created_at, updated_at)
                    VALUES (?, ?, ?, 'circle', ?, ?, ?, ?, ?, ?, ?)
                    """, bytes(newId()), bytes(recipient), bytes(actor), bytes(circle), type, bytes(object),
                    time, bytes(id), time, time);
        }
        return id;
    }

    /**
     * 【辅助方法】：读取本人时光列表的原始响应。
     */
    ResultActions albums(UUID user) throws Exception {
        return request(user, get("/albums"));
    }

    /**
     * 【辅助方法】：读取时光详情的原始响应。
     */
    ResultActions albumDetail(UUID user, UUID album) throws Exception {
        return request(user, get("/albums/{id}", album));
    }

    /**
     * 【辅助方法】：读取时光线的原始响应。
     */
    ResultActions albumMoments(UUID user, UUID album) throws Exception {
        return request(user, get("/albums/{id}/moments", album));
    }

    /**
     * 【辅助方法】：构造创建或修改时光的完整请求体。
     */
    ObjectNode albumBody(String name, String description, UUID cover, UUID... moments) {
        ObjectNode body = json.createObjectNode().put("name", name);
        if (description == null) {
            body.putNull("description");
        } else {
            body.put("description", description);
        }
        if (cover == null) {
            body.putNull("coverFileId");
        } else {
            body.put("coverFileId", cover.toString());
        }
        var ids = body.putArray("momentIds");
        for (UUID moment : moments) {
            ids.add(moment.toString());
        }
        return body;
    }

    /**
     * 【辅助方法】：构造只含瞬间 ID 的请求体。
     */
    private ObjectNode momentIdsBody(UUID... moments) {
        ObjectNode body = json.createObjectNode();
        var ids = body.putArray("momentIds");
        for (UUID moment : moments) {
            ids.add(moment.toString());
        }
        return body;
    }

    /**
     * 【辅助方法】：把时光列表游标展开为查询参数。
     */
    private void addAlbumCursor(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                                JsonNode cursor) {
        if (cursor == null || cursor.isMissingNode() || cursor.isNull()) {
            return;
        }
        request.param("cursor.createdAt", cursor.path("createdAt").asString())
                .param("cursor.id", cursor.path("id").asString());
    }

    /**
     * 【辅助方法】：把时光线游标展开为查询参数。
     */
    private void addMomentCursor(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                                 JsonNode cursor) {
        if (cursor == null || cursor.isMissingNode() || cursor.isNull()) {
            return;
        }
        request.param("cursor.memoryTime", cursor.path("memoryTime").asString())
                .param("cursor.id", cursor.path("id").asString());
    }

    /**
     * 【辅助方法】：生成用于测试夹具的 UUIDv7。
     */
    UUID newId() {
        return UuidCreator.getTimeOrderedEpoch();
    }

    /**
     * 【辅助方法】：登记具备独立身份的测试用户。
     */
    private UUID user(String nickname) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO app_user (id, username, password_hash, nickname, created_at, updated_at)
                VALUES (?, ?, 'unused', ?, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), "customer-" + id, nickname);
        return id;
    }

    /**
     * 【辅助方法】：根据 UUID 截取并去除连字符生成邀请码。
     */
    private static String inviteCode(UUID id) {
        return id.toString().substring(19).replace("-", "");
    }

    /**
     * 【辅助方法】：将时间转换为迁移脚本定义的 UTC 数据库时间。
     */
    private static LocalDateTime utc(String time) {
        return LocalDateTime.ofInstant(Instant.parse(time), ZoneOffset.UTC);
    }

    /**
     * 【辅助方法】：将 UUID 转换为 16 字节数组以便写入数据库。
     */
    private static byte[] bytes(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }
}

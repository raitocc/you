package com.you.youbackend.circle;

import com.github.f4b6a3.uuid.UuidCreator;
import com.you.youbackend.CustomerTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** 圈子客户测试使用的业务夹具和接口操作。 */
abstract class CircleCustomerTestSupport extends CustomerTestSupport {
    static final String MEMORY_TIME = "2026-11-18T10:00:00Z";
    static final String CREATED_AT = "2026-11-21T10:00:00Z";
    static final String SHARED_AT = "2026-11-22T10:00:00Z";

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
     * 【辅助方法】：开始构造一条圈子夹具。
     */
    CircleSeed circle(UUID creator, String name) {
        return new CircleSeed(creator, name);
    }

    /**
     * 【辅助方法】：以指定用户身份创建圈子。
     */
    ResultActions createCircle(UUID user, UUID id, String name, String description, UUID avatar) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("id", id.toString())
                .put("name", name);
        if (description == null) {
            body.putNull("description");
        } else {
            body.put("description", description);
        }
        if (avatar == null) {
            body.putNull("avatarFileId");
        } else {
            body.put("avatarFileId", avatar.toString());
        }
        return request(user, post("/circles"), body);
    }

    /**
     * 【辅助方法】：读取本人圈子列表的原始响应。
     */
    ResultActions circles(UUID user) throws Exception {
        return request(user, get("/circles"));
    }

    /**
     * 【辅助方法】：读取本人圈子列表，断言成功。
     */
    ResultActions browseCircles(UUID user) throws Exception {
        return success(circles(user));
    }

    /**
     * 【辅助方法】：按游标读取本人圈子列表。
     */
    ResultActions browseCircles(UUID user, int limit, JsonNode cursor) throws Exception {
        var builder = get("/circles").param("limit", String.valueOf(limit));
        addCircleCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：读取圈子详情的原始响应。
     */
    ResultActions circleDetail(UUID user, UUID circle) throws Exception {
        return request(user, get("/circles/{id}", circle));
    }

    /**
     * 【辅助方法】：读取圈子详情，断言成功。
     */
    ResultActions browseCircleDetail(UUID user, UUID circle) throws Exception {
        return success(circleDetail(user, circle));
    }

    /**
     * 【辅助方法】：以创建者身份全量保存圈子信息。
     */
    ResultActions updateCircle(UUID user, UUID circle, String name, String description, UUID avatar) throws Exception {
        ObjectNode body = json.createObjectNode().put("name", name);
        if (description == null) {
            body.putNull("description");
        } else {
            body.put("description", description);
        }
        if (avatar == null) {
            body.putNull("avatarFileId");
        } else {
            body.put("avatarFileId", avatar.toString());
        }
        return request(user, put("/circles/{id}", circle), body);
    }

    /**
     * 【辅助方法】：读取圈子邀请状态的原始响应。
     */
    ResultActions circleInvitation(UUID user, UUID circle) throws Exception {
        return request(user, get("/circles/{id}/invitation", circle));
    }

    /**
     * 【辅助方法】：读取圈子邀请状态，断言成功。
     */
    ResultActions browseCircleInvitation(UUID user, UUID circle) throws Exception {
        return success(circleInvitation(user, circle));
    }

    /**
     * 【辅助方法】：开启或关闭圈子邀请。
     */
    ResultActions updateCircleInvitation(UUID user, UUID circle, boolean inviteEnabled) throws Exception {
        ObjectNode body = json.createObjectNode().put("inviteEnabled", inviteEnabled);
        return request(user, put("/circles/{id}/invitation", circle), body);
    }

    /**
     * 【辅助方法】：重置圈子邀请码。
     */
    ResultActions resetCircleInvitation(UUID user, UUID circle) throws Exception {
        return request(user, post("/circles/{id}/invitation/reset", circle));
    }

    /**
     * 【辅助方法】：通过邀请码查看圈子加入预览。
     */
    ResultActions previewCircleJoin(UUID user, String inviteCode) throws Exception {
        ObjectNode body = json.createObjectNode().put("inviteCode", inviteCode);
        return request(user, post("/circles/join-preview"), body);
    }

    /**
     * 【辅助方法】：通过邀请码确认加入圈子。
     */
    ResultActions joinCircle(UUID user, String inviteCode) throws Exception {
        ObjectNode body = json.createObjectNode().put("inviteCode", inviteCode);
        return request(user, post("/circles/join"), body);
    }

    /**
     * 【辅助方法】：创建者移除圈子成员。
     */
    ResultActions removeCircleMember(UUID user, UUID circle, UUID target) throws Exception {
        return request(user, delete("/circles/{id}/members/{userId}", circle, target));
    }

    /**
     * 【辅助方法】：创建者解除加入限制。
     */
    ResultActions clearCircleJoinRestriction(UUID user, UUID circle, UUID target) throws Exception {
        return request(user, delete("/circles/{id}/join-restrictions/{userId}", circle, target));
    }

    /**
     * 【辅助方法】：读取被限制加入的用户的原始响应。
     */
    ResultActions circleJoinRestrictions(UUID user, UUID circle) throws Exception {
        return request(user, get("/circles/{id}/join-restrictions", circle));
    }

    /**
     * 【辅助方法】：读取被限制加入的用户，断言成功。
     */
    ResultActions browseCircleJoinRestrictions(UUID user, UUID circle) throws Exception {
        return success(circleJoinRestrictions(user, circle));
    }

    /**
     * 【辅助方法】：普通成员退出圈子。
     */
    ResultActions leaveCircle(UUID user, UUID circle) throws Exception {
        return request(user, delete("/circles/{id}/members/me", circle));
    }

    /**
     * 【辅助方法】：创建者解散圈子。
     */
    ResultActions dissolveCircle(UUID user, UUID circle) throws Exception {
        return request(user, delete("/circles/{id}", circle));
    }

    /**
     * 【辅助方法】：把本人内容分享到多个圈子。
     */
    ResultActions shareToCircles(UUID user, String objectType, UUID objectId, UUID... circleIds) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("objectType", objectType)
                .put("objectId", objectId.toString());
        var ids = body.putArray("circleIds");
        for (UUID circleId : circleIds) {
            ids.add(circleId.toString());
        }
        return request(user, post("/circles/shares"), body);
    }

    /**
     * 【辅助方法】：撤回圈内分享。
     */
    ResultActions withdrawCircleShare(UUID user, UUID circle, UUID share) throws Exception {
        return request(user, delete("/circles/{circleId}/shares/{shareId}", circle, share));
    }

    /**
     * 【辅助方法】：读取圈内分享流的原始响应。
     */
    ResultActions circleShares(UUID user, UUID circle) throws Exception {
        return request(user, get("/circles/{id}/shares", circle));
    }

    /**
     * 【辅助方法】：读取圈内分享流，断言成功。
     */
    ResultActions browseCircleShares(UUID user, UUID circle) throws Exception {
        return success(circleShares(user, circle));
    }

    /**
     * 【辅助方法】：按游标读取圈内分享流。
     */
    ResultActions browseCircleShares(UUID user, UUID circle, int limit, JsonNode cursor) throws Exception {
        var builder = get("/circles/{id}/shares", circle).param("limit", String.valueOf(limit));
        addShareCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：读取圈子分享瞬间详情的原始响应。
     */
    ResultActions circleShareMoment(UUID user, UUID circle, UUID share) throws Exception {
        return request(user, get("/circles/{circleId}/shares/{shareId}/moment", circle, share));
    }

    /**
     * 【辅助方法】：读取圈子分享的瞬间详情。
     */
    ResultActions browseCircleShareMoment(UUID user, UUID circle, UUID share) throws Exception {
        return success(circleShareMoment(user, circle, share));
    }

    /**
     * 【辅助方法】：读取圈子分享时光详情的原始响应。
     */
    ResultActions circleShareAlbum(UUID user, UUID circle, UUID share) throws Exception {
        return request(user, get("/circles/{circleId}/shares/{shareId}/album", circle, share));
    }

    /**
     * 【辅助方法】：读取圈子分享的时光详情。
     */
    ResultActions browseCircleShareAlbum(UUID user, UUID circle, UUID share) throws Exception {
        return success(circleShareAlbum(user, circle, share));
    }

    /**
     * 【辅助方法】：读取圈子共享时光瞬间列表的原始响应。
     */
    ResultActions circleShareAlbumMoments(UUID user, UUID circle, UUID share) throws Exception {
        return request(user, get("/circles/{circleId}/shares/{shareId}/moments", circle, share));
    }

    /**
     * 【辅助方法】：读取圈子共享时光的瞬间列表。
     */
    ResultActions browseCircleShareAlbumMoments(UUID user, UUID circle, UUID share) throws Exception {
        return success(circleShareAlbumMoments(user, circle, share));
    }

    /**
     * 【辅助方法】：按游标读取圈子共享时光的瞬间列表。
     */
    ResultActions browseCircleShareAlbumMoments(UUID user, UUID circle, UUID share, int limit, JsonNode cursor)
            throws Exception {
        var builder = get("/circles/{circleId}/shares/{shareId}/moments", circle, share)
                .param("limit", String.valueOf(limit));
        addMomentCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：读取圈子共享时光内瞬间详情的原始响应。
     */
    ResultActions circleShareAlbumMoment(UUID user, UUID circle, UUID share, UUID moment) throws Exception {
        return request(user,
                get("/circles/{circleId}/shares/{shareId}/moments/{momentId}", circle, share, moment));
    }

    /**
     * 【辅助方法】：读取圈子共享时光内的瞬间详情。
     */
    ResultActions browseCircleShareAlbumMoment(UUID user, UUID circle, UUID share, UUID moment) throws Exception {
        return success(circleShareAlbumMoment(user, circle, share, moment));
    }

    /**
     * 【辅助方法】：读取本人瞬间流。
     */
    ResultActions browseYours(UUID user) throws Exception {
        return success(request(user, get("/moments/yours")));
    }

    /**
     * 【辅助方法】：断言圈内分享流的分享 ID 顺序。
     */
    void feedShareIds(ResultActions response, UUID... expected) throws Exception {
        response.andExpect(jsonPath("$.data.items", hasSize(expected.length)));
        if (expected.length > 0) {
            String[] ids = new String[expected.length];
            for (int index = 0; index < expected.length; index++) {
                ids[index] = expected[index].toString();
            }
            response.andExpect(jsonPath("$.data.items[*].id", contains(ids)));
        }
    }

    /**
     * 【辅助方法】：断言圈内分享流中的瞬间 ID 顺序。
     */
    void feedMomentIds(ResultActions response, UUID... expected) throws Exception {
        response.andExpect(jsonPath("$.data.items", hasSize(expected.length)));
        if (expected.length > 0) {
            String[] ids = new String[expected.length];
            for (int index = 0; index < expected.length; index++) {
                ids[index] = expected[index].toString();
            }
            response.andExpect(jsonPath("$.data.items[*].moment.id", contains(ids)));
        }
    }

    /**
     * 【辅助方法】：断言圈内分享流中的时光 ID 顺序。
     */
    void feedAlbumIds(ResultActions response, UUID... expected) throws Exception {
        response.andExpect(jsonPath("$.data.items", hasSize(expected.length)));
        if (expected.length > 0) {
            String[] ids = new String[expected.length];
            for (int index = 0; index < expected.length; index++) {
                ids[index] = expected[index].toString();
            }
            response.andExpect(jsonPath("$.data.items[*].album.id", contains(ids)));
        }
    }

    /**
     * 【辅助方法】：断言被限制加入的用户 ID 顺序。
     */
    void restrictionUserIds(ResultActions response, UUID... expected) throws Exception {
        response.andExpect(jsonPath("$.data", hasSize(expected.length)));
        if (expected.length > 0) {
            String[] ids = new String[expected.length];
            for (int index = 0; index < expected.length; index++) {
                ids[index] = expected[index].toString();
            }
            response.andExpect(jsonPath("$.data[*].user.id", contains(ids)));
        }
    }

    /**
     * 【辅助方法】：插入已就绪的图片。
     */
    UUID image(UUID owner) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO media_file (id, owner_user_id, storage_key, mime_type, byte_size, created_at, updated_at)
                VALUES (?, ?, ?, 'image/jpeg', 12, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), bytes(owner), "customer-circle/" + id + ".jpg");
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
                """, bytes(id), bytes(owner), "customer-circle/" + id + ".txt");
        return id;
    }

    /**
     * 【辅助方法】：预置纯文字瞬间。
     */
    UUID moment(UUID author, String body) {
        return moment(author, body, MEMORY_TIME, CREATED_AT, false);
    }

    /**
     * 【辅助方法】：按指定发生时间预置纯文字瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime) {
        return moment(author, body, memoryTime, CREATED_AT, false);
    }

    /**
     * 【辅助方法】：按指定状态预置纯文字瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime, String createdAt, boolean deleted) {
        return moment(author, null, body, memoryTime, createdAt, List.of(), List.of(), null, deleted);
    }

    /**
     * 【辅助方法】：按完整展示字段预置瞬间。
     */
    UUID moment(UUID author, String title, String body, String memoryTime,
                List<UUID> images, List<String> tags, String mood) {
        return moment(author, title, body, memoryTime, CREATED_AT, images, tags, mood, false);
    }

    /**
     * 【辅助方法】：按完整字段和时间预置瞬间。
     */
    UUID moment(UUID author, String title, String body, String memoryTime, String createdAt,
                List<UUID> images, List<String> tags, String mood, boolean deleted) {
        UUID id = newId();
        LocalDateTime created = utc(createdAt);
        jdbc.update("""
                INSERT INTO moment (id, created_at, updated_at, author_user_id, title, body, mood,
                                    memory_time, deleted_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, bytes(id), created, created, bytes(author), title, body, mood, utc(memoryTime),
                deleted ? created : null);
        for (int index = 0; index < images.size(); index++) {
            jdbc.update("""
                    INSERT INTO moment_image (id, moment_id, file_id, sort_order, created_at, updated_at, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, bytes(newId()), bytes(id), bytes(images.get(index)), index + 1,
                    created, created, deleted ? created : null);
        }
        for (String tag : tags) {
            jdbc.update("""
                    INSERT INTO moment_tag (id, moment_id, tag_name, created_at, updated_at, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, bytes(newId()), bytes(id), tag, created, created, deleted ? created : null);
        }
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
     * 【辅助方法】：按状态预置时光及其瞬间关联。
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
     * 【辅助方法】：预置圈子分享关系。
     */
    UUID circleShare(UUID circle, UUID sharer, String objectType, UUID objectId, String sharedAt, boolean revoked) {
        UUID id = newId();
        LocalDateTime time = utc(sharedAt);
        jdbc.update("""
                INSERT INTO circle_share (id, created_at, updated_at, circle_id, object_type, object_id,
                                          sharer_user_id, shared_at, deleted_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, bytes(id), time, time, bytes(circle), objectType, bytes(objectId),
                bytes(sharer), time, revoked ? time.plusSeconds(1) : null);
        return id;
    }

    /**
     * 【辅助方法】：预置圈子分享关系，使用默认分享时间。
     */
    UUID circleShare(UUID circle, UUID sharer, String objectType, UUID objectId) {
        return circleShare(circle, sharer, objectType, objectId, SHARED_AT, false);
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
                """, bytes(id), "customer-circle-" + id, nickname);
        return id;
    }

    /**
     * 【辅助方法】：把圈子列表游标展开为查询参数。
     */
    private void addCircleCursor(MockHttpServletRequestBuilder request, JsonNode cursor) {
        if (cursor == null || cursor.isMissingNode() || cursor.isNull()) {
            return;
        }
        request.param("cursor.joinedAt", cursor.path("joinedAt").asString())
                .param("cursor.id", cursor.path("id").asString());
    }

    /**
     * 【辅助方法】：把分享流游标展开为查询参数。
     */
    private void addShareCursor(MockHttpServletRequestBuilder request, JsonNode cursor) {
        if (cursor == null || cursor.isMissingNode() || cursor.isNull()) {
            return;
        }
        request.param("cursor.sharedAt", cursor.path("sharedAt").asString())
                .param("cursor.id", cursor.path("id").asString());
    }

    /**
     * 【辅助方法】：把瞬间流游标展开为查询参数。
     */
    private void addMomentCursor(MockHttpServletRequestBuilder request, JsonNode cursor) {
        if (cursor == null || cursor.isMissingNode() || cursor.isNull()) {
            return;
        }
        request.param("cursor.memoryTime", cursor.path("memoryTime").asString())
                .param("cursor.id", cursor.path("id").asString());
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

    /**
     * 【辅助方法】：根据 UUID 生成默认邀请码。
     */
    private static String defaultInviteCode(UUID id) {
        return id.toString().replace("-", "").substring(16);
    }

    /** 圈子夹具构造器，按 YAML 的 given 语义写入数据库。 */
    final class CircleSeed {
        private final UUID creator;
        private final String name;
        private final List<UUID> members = new ArrayList<>();
        private final List<UUID> leftMembers = new ArrayList<>();
        private final List<UUID> restrictedMembers = new ArrayList<>();
        private String description;
        private String createdAt = CREATED_AT;
        private UUID avatar;
        private String inviteCode;
        private boolean inviteDisabled;
        private boolean dissolved;

        private CircleSeed(UUID creator, String name) {
            this.creator = creator;
            this.name = name;
        }

        CircleSeed description(String value) {
            description = value;
            return this;
        }

        CircleSeed createdAt(String value) {
            createdAt = value;
            return this;
        }

        CircleSeed avatar(UUID value) {
            avatar = value;
            return this;
        }

        CircleSeed inviteCode(String value) {
            inviteCode = value;
            return this;
        }

        CircleSeed inviteDisabled() {
            inviteDisabled = true;
            return this;
        }

        CircleSeed dissolved() {
            dissolved = true;
            return this;
        }

        CircleSeed members(UUID... values) {
            members.addAll(List.of(values));
            return this;
        }

        CircleSeed leftMembers(UUID... values) {
            leftMembers.addAll(List.of(values));
            return this;
        }

        CircleSeed restrictedMembers(UUID... values) {
            restrictedMembers.addAll(List.of(values));
            return this;
        }

        UUID create() {
            UUID id = newId();
            LocalDateTime time = utc(createdAt);
            boolean inviteEnabled = !inviteDisabled && !dissolved;
            jdbc.update("""
                    INSERT INTO circle (id, created_at, updated_at, creator_user_id, name, description,
                                        avatar_file_id, invite_enabled, invite_code, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, bytes(id), time, time, bytes(creator), name, description,
                    avatar == null ? null : bytes(avatar), inviteEnabled,
                    inviteCode == null ? defaultInviteCode(id) : inviteCode, dissolved ? time : null);

            List<UUID> activeMembers = new ArrayList<>(members);
            if (!activeMembers.contains(creator)) {
                activeMembers.add(0, creator);
            }
            for (int index = 0; index < activeMembers.size(); index++) {
                insertMember(id, activeMembers.get(index), time.plusSeconds(index),
                        dissolved ? time : null, false);
            }
            int offset = activeMembers.size();
            for (int index = 0; index < leftMembers.size(); index++) {
                LocalDateTime joinedAt = time.plusSeconds(offset + index);
                insertMember(id, leftMembers.get(index), joinedAt, joinedAt.plusSeconds(1), false);
            }
            offset += leftMembers.size();
            for (int index = 0; index < restrictedMembers.size(); index++) {
                LocalDateTime joinedAt = time.plusSeconds(offset + index);
                insertMember(id, restrictedMembers.get(index), joinedAt, joinedAt.plusSeconds(1), true);
            }
            return id;
        }

        private void insertMember(UUID circle, UUID user, LocalDateTime joinedAt,
                                  LocalDateTime leftAt, boolean restricted) {
            jdbc.update("""
                    INSERT INTO circle_member (id, created_at, updated_at, circle_id, user_id,
                                               join_restricted, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, bytes(newId()), joinedAt, joinedAt, bytes(circle), bytes(user),
                    restricted, leftAt);
        }
    }
}

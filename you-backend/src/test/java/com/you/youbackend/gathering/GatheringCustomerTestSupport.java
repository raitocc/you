package com.you.youbackend.gathering;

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

/** 同行客户测试使用的业务夹具和接口操作。 */
abstract class GatheringCustomerTestSupport extends CustomerTestSupport {
    static final String MEMORY_TIME = "2026-11-20T10:00:00Z";
    static final String CREATED_AT = "2026-11-21T10:00:00Z";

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
     * 【辅助方法】：开始构造一条同行夹具。
     */
    GatheringSeed gathering(UUID creator, String name) {
        return new GatheringSeed(creator, name);
    }

    /**
     * 【辅助方法】：以指定用户身份创建同行，并返回原始响应。
     */
    ResultActions createGathering(UUID user, String name, String description) throws Exception {
        return request(user, post("/gatherings"), gatheringBody(name, description));
    }

    /**
     * 【辅助方法】：提交自定义的创建同行请求体。
     */
    ResultActions createGathering(UUID user, ObjectNode body) throws Exception {
        return request(user, post("/gatherings"), body);
    }

    /**
     * 【辅助方法】：以指定用户身份全量修改同行信息。
     */
    ResultActions updateGathering(UUID user, UUID gathering, String name, String description) throws Exception {
        return request(user, put("/gatherings/{id}", gathering), gatheringBody(name, description));
    }

    /**
     * 【辅助方法】：提交自定义的修改同行请求体。
     */
    ResultActions updateGathering(UUID user, UUID gathering, ObjectNode body) throws Exception {
        return request(user, put("/gatherings/{id}", gathering), body);
    }

    /**
     * 【辅助方法】：读取本人同行列表的原始响应。
     */
    ResultActions gatherings(UUID user) throws Exception {
        return request(user, get("/gatherings"));
    }

    /**
     * 【辅助方法】：读取本人同行列表，断言成功。
     */
    ResultActions browseGatherings(UUID user) throws Exception {
        return success(gatherings(user));
    }

    /**
     * 【辅助方法】：按游标读取本人同行列表。
     */
    ResultActions browseGatherings(UUID user, int limit, JsonNode cursor) throws Exception {
        var builder = get("/gatherings").param("limit", String.valueOf(limit));
        addGatheringCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：读取同行详情的原始响应。
     */
    ResultActions gatheringDetail(UUID user, UUID gathering) throws Exception {
        return request(user, get("/gatherings/{id}", gathering));
    }

    /**
     * 【辅助方法】：读取同行详情，断言成功。
     */
    ResultActions browseGatheringDetail(UUID user, UUID gathering) throws Exception {
        return success(gatheringDetail(user, gathering));
    }

    /**
     * 【辅助方法】：读取同行成员的原始响应。
     */
    ResultActions gatheringMembers(UUID user, UUID gathering) throws Exception {
        return request(user, get("/gatherings/{id}/members", gathering));
    }

    /**
     * 【辅助方法】：读取同行成员，断言成功。
     */
    ResultActions browseGatheringMembers(UUID user, UUID gathering) throws Exception {
        return success(gatheringMembers(user, gathering));
    }

    /**
     * 【辅助方法】：读取同行瞬间列表的原始响应。
     */
    ResultActions gatheringMoments(UUID user, UUID gathering) throws Exception {
        return request(user, get("/gatherings/{id}/moments", gathering));
    }

    /**
     * 【辅助方法】：读取同行瞬间列表，断言成功。
     */
    ResultActions browseGatheringMoments(UUID user, UUID gathering) throws Exception {
        return success(gatheringMoments(user, gathering));
    }

    /**
     * 【辅助方法】：按游标读取同行瞬间列表。
     */
    ResultActions browseGatheringMoments(UUID user, UUID gathering, int limit, JsonNode cursor) throws Exception {
        var builder = get("/gatherings/{id}/moments", gathering).param("limit", String.valueOf(limit));
        addMomentCursor(builder, cursor);
        return success(request(user, builder));
    }

    /**
     * 【辅助方法】：通过同行入口读取瞬间详情。
     */
    ResultActions browseGatheringMomentDetail(UUID user, UUID gathering, UUID moment) throws Exception {
        return success(request(user, get("/gatherings/{gatheringId}/moments/{momentId}", gathering, moment)));
    }

    /**
     * 【辅助方法】：读取本人瞬间流。
     */
    ResultActions browseYours(UUID user) throws Exception {
        return success(request(user, get("/moments/yours")));
    }

    /**
     * 【辅助方法】：以指定用户身份退出同行。
     */
    ResultActions leaveGathering(UUID user, UUID gathering) throws Exception {
        return request(user, post("/gatherings/{id}/leave", gathering));
    }

    /**
     * 【辅助方法】：以指定用户身份结束同行。
     */
    ResultActions endGathering(UUID user, UUID gathering) throws Exception {
        return request(user, post("/gatherings/{id}/end", gathering));
    }

    /**
     * 【辅助方法】：以指定用户身份解散同行。
     */
    ResultActions dissolveGathering(UUID user, UUID gathering) throws Exception {
        return request(user, delete("/gatherings/{id}", gathering));
    }

    /**
     * 【辅助方法】：以指定用户身份批量关联瞬间到同行。
     */
    ResultActions addGatheringMoments(UUID user, UUID gathering, UUID... moments) throws Exception {
        return request(user, post("/gatherings/{id}/moments", gathering), momentIdsBody(moments));
    }

    /**
     * 【辅助方法】：以指定用户身份批量取消同行中的瞬间关联。
     */
    ResultActions removeGatheringMoments(UUID user, UUID gathering, UUID... moments) throws Exception {
        return request(user, post("/gatherings/{id}/moments/remove", gathering), momentIdsBody(moments));
    }

    /**
     * 【辅助方法】：通过长期邀请码查看加入预览。
     */
    ResultActions previewGatheringJoin(UUID user, String inviteCode) throws Exception {
        return request(user, get("/gatherings/join-preview").param("inviteCode", inviteCode));
    }

    /**
     * 【辅助方法】：通过长期邀请码确认加入同行。
     */
    ResultActions joinGathering(UUID user, String inviteCode) throws Exception {
        ObjectNode body = json.createObjectNode().put("inviteCode", inviteCode);
        return request(user, post("/gatherings/join"), body);
    }

    /**
     * 【辅助方法】：开启面对面邀请。
     */
    ResultActions openFaceToFace(UUID user, UUID gathering, String faceCode,
                                 double latitude, double longitude) throws Exception {
        return request(user, post("/gatherings/{id}/face-to-face", gathering),
                faceBody(faceCode, latitude, longitude));
    }

    /**
     * 【辅助方法】：查找附近面对面候选。
     */
    ResultActions previewFaceToFace(UUID user, String faceCode,
                                    double latitude, double longitude) throws Exception {
        return request(user, get("/gatherings/face-to-face/join-preview")
                .param("faceCode", faceCode)
                .param("latitude", String.valueOf(latitude))
                .param("longitude", String.valueOf(longitude)));
    }

    /**
     * 【辅助方法】：通过面对面短码确认加入同行。
     */
    ResultActions joinFaceToFace(UUID user, UUID gathering, String faceCode) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("gatheringId", gathering.toString())
                .put("faceCode", faceCode);
        return request(user, post("/gatherings/face-to-face/join"), body);
    }

    /**
     * 【辅助方法】：删除瞬间，用于构造真实的已删除状态。
     */
    ResultActions deleteMoment(UUID user, UUID moment) throws Exception {
        return success(request(user, delete("/moments/{id}", moment)));
    }

    /**
     * 【辅助方法】：从成功响应中取出同行 ID。
     */
    UUID gatheringId(ResultActions response) throws Exception {
        return UUID.fromString(data(response).path("id").asString());
    }

    /**
     * 【辅助方法】：断言面对面候选的顺序。
     */
    void candidateIds(ResultActions response, UUID... expected) throws Exception {
        response.andExpect(jsonPath("$.data", hasSize(expected.length)));
        if (expected.length > 0) {
            String[] ids = new String[expected.length];
            for (int index = 0; index < expected.length; index++) {
                ids[index] = expected[index].toString();
            }
            response.andExpect(jsonPath("$.data[*].gathering.id", contains(ids)));
        }
    }

    /**
     * 【辅助方法】：预置纯文字瞬间，使用默认记忆时间和发布时间。
     */
    UUID moment(UUID author, String body) {
        return moment(author, body, MEMORY_TIME, CREATED_AT, null, false);
    }

    /**
     * 【辅助方法】：按指定记忆时间预置纯文字瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime) {
        return moment(author, body, memoryTime, CREATED_AT, null, false);
    }

    /**
     * 【辅助方法】：按指定记忆时间和发布时间预置纯文字瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime, String createdAt) {
        return moment(author, body, memoryTime, createdAt, null, false);
    }

    /**
     * 【辅助方法】：按指定记忆时间预置同行中的纯文字瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime, UUID gathering) {
        return moment(author, body, memoryTime, CREATED_AT, gathering, false);
    }

    /**
     * 【辅助方法】：按指定时间、同行归属和状态插入瞬间。
     */
    UUID moment(UUID author, String body, String memoryTime, String createdAt,
                UUID gathering, boolean deleted) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO moment (id, author_user_id, body, memory_time, created_at, updated_at,
                                    gathering_id, deleted_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, bytes(id), bytes(author), body, utc(memoryTime), utc(createdAt), utc(createdAt),
                deleted || gathering == null ? null : bytes(gathering), deleted ? utc(createdAt) : null);
        return id;
    }

    /**
     * 【辅助方法】：构造创建或修改同行的请求体。
     */
    private ObjectNode gatheringBody(String name, String description) {
        ObjectNode body = json.createObjectNode().put("name", name);
        if (description == null) {
            body.putNull("description");
        } else {
            body.put("description", description);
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
     * 【辅助方法】：构造面对面请求体。
     */
    private ObjectNode faceBody(String faceCode, double latitude, double longitude) {
        return json.createObjectNode()
                .put("faceCode", faceCode)
                .put("latitude", latitude)
                .put("longitude", longitude);
    }

    /**
     * 【辅助方法】：把同行列表游标展开为查询参数。
     */
    private void addGatheringCursor(MockHttpServletRequestBuilder request, JsonNode cursor) {
        if (cursor == null || cursor.isMissingNode() || cursor.isNull()) {
            return;
        }
        request.param("cursor.createdAt", cursor.path("createdAt").asString())
                .param("cursor.id", cursor.path("id").asString());
    }

    /**
     * 【辅助方法】：把同行瞬间游标展开为查询参数。
     */
    private void addMomentCursor(MockHttpServletRequestBuilder request, JsonNode cursor) {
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
     * 【辅助方法】：根据 UUID 截取并去除连字符生成默认邀请码。
     */
    private static String defaultInviteCode(UUID id) {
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

    /** 同行夹具构造器，按 YAML 的 given 语义写入数据库。 */
    final class GatheringSeed {
        private final UUID creator;
        private final String name;
        private final List<UUID> members = new ArrayList<>();
        private final List<UUID> leftMembers = new ArrayList<>();
        private final List<UUID> moments = new ArrayList<>();
        private String description;
        private String createdAt = CREATED_AT;
        private String inviteCode;
        private String faceCode;
        private boolean inviteDisabled;
        private boolean ended;
        private boolean dissolved;

        private GatheringSeed(UUID creator, String name) {
            this.creator = creator;
            this.name = name;
        }

        GatheringSeed description(String value) {
            description = value;
            return this;
        }

        GatheringSeed createdAt(String value) {
            createdAt = value;
            return this;
        }

        GatheringSeed inviteCode(String value) {
            inviteCode = value;
            return this;
        }

        GatheringSeed faceCode(String value) {
            faceCode = value;
            return this;
        }

        GatheringSeed inviteDisabled() {
            inviteDisabled = true;
            return this;
        }

        GatheringSeed ended() {
            ended = true;
            return this;
        }

        GatheringSeed dissolved() {
            dissolved = true;
            return this;
        }

        GatheringSeed members(UUID... values) {
            members.addAll(List.of(values));
            return this;
        }

        GatheringSeed leftMembers(UUID... values) {
            leftMembers.addAll(List.of(values));
            return this;
        }

        GatheringSeed moments(UUID... values) {
            moments.addAll(List.of(values));
            return this;
        }

        UUID create() {
            UUID id = newId();
            LocalDateTime time = utc(createdAt);
            boolean inviteEnabled = !inviteDisabled && !ended && !dissolved;
            jdbc.update("""
                    INSERT INTO gathering (id, created_at, updated_at, creator_user_id, name, description,
                                           status, invite_enabled, invite_code, face_code, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, bytes(id), time, time, bytes(creator), name, description,
                    ended ? 2 : 1, inviteEnabled, inviteCode == null ? defaultInviteCode(id) : inviteCode,
                    faceCode, dissolved ? time : null);

            List<UUID> activeMembers = new ArrayList<>(members);
            if (!activeMembers.contains(creator)) {
                activeMembers.add(0, creator);
            }
            for (int index = 0; index < activeMembers.size(); index++) {
                insertMember(id, activeMembers.get(index), time.plusSeconds(index), null);
            }
            for (int index = 0; index < leftMembers.size(); index++) {
                LocalDateTime joinedAt = time.plusSeconds(activeMembers.size() + index);
                insertMember(id, leftMembers.get(index), joinedAt, joinedAt.plusSeconds(1));
            }
            for (UUID moment : moments) {
                jdbc.update("UPDATE moment SET gathering_id = ? WHERE id = ?", bytes(id), bytes(moment));
            }
            return id;
        }

        private void insertMember(UUID gathering, UUID user, LocalDateTime joinedAt, LocalDateTime leftAt) {
            jdbc.update("""
                    INSERT INTO gathering_member (id, gathering_id, user_id, created_at, updated_at, deleted_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, bytes(newId()), bytes(gathering), bytes(user), joinedAt, joinedAt, leftAt);
        }
    }
}

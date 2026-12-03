package com.you.youbackend.media;

import com.github.f4b6a3.uuid.UuidCreator;
import com.you.youbackend.CustomerTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.node.ObjectNode;

import java.nio.ByteBuffer;
import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 媒体客户测试使用的用户和文件夹具。 */
abstract class MediaCustomerTestSupport extends CustomerTestSupport {
    UUID a;
    UUID b;

    /**
     * 【在每个测试之前】：独立准备已注册用户 A、B。
     */
    @BeforeEach
    void createUsers() {
        a = user("customer-media-a");
        b = user("customer-media-b");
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
     * 【辅助方法】：申请图片上传地址。
     */
    ResultActions createUpload(UUID user, long byteSize, String mimeType) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("byteSize", byteSize)
                .put("mimeType", mimeType);
        return request(user, post("/media/uploads"), body);
    }

    /**
     * 【辅助方法】：提交自定义的上传申请请求体。
     */
    ResultActions createUpload(UUID user, ObjectNode body) throws Exception {
        return request(user, post("/media/uploads"), body);
    }

    /**
     * 【辅助方法】：提交不是合法 JSON 的上传申请请求体。
     */
    ResultActions createUploadRaw(UUID user, String body) throws Exception {
        return request(user, post("/media/uploads").contentType(APPLICATION_JSON).content(body));
    }

    /**
     * 【辅助方法】：读取图片上传就绪状态的原始响应。
     */
    ResultActions uploadStatus(UUID user, UUID fileId) throws Exception {
        return request(user, get("/media/uploads/{fileId}", fileId));
    }

    /**
     * 【辅助方法】：读取图片上传就绪状态，断言成功。
     */
    ResultActions browseUploadStatus(UUID user, UUID fileId) throws Exception {
        return success(uploadStatus(user, fileId));
    }

    /**
     * 【辅助方法】：使用原始路径值读取上传就绪状态。
     */
    ResultActions uploadStatusRaw(UUID user, String fileId) throws Exception {
        return request(user, get("/media/uploads/{fileId}", fileId));
    }

    /**
     * 【辅助方法】：从成功响应中取出文件 ID。
     */
    UUID fileId(ResultActions response) throws Exception {
        return UUID.fromString(data(response).path("fileId").asString());
    }

    /**
     * 【辅助方法】：插入已登记的图片。
     */
    UUID image(UUID owner) {
        return mediaFile(owner, "image/jpeg", false);
    }

    /**
     * 【辅助方法】：插入类型不合法的文件。
     */
    UUID failedImage(UUID owner) {
        return mediaFile(owner, "text/plain", false);
    }

    /**
     * 【辅助方法】：插入已删除的图片。
     */
    UUID deletedImage(UUID owner) {
        return mediaFile(owner, "image/jpeg", true);
    }

    /**
     * 【辅助方法】：生成用于测试夹具的 UUIDv7。
     */
    UUID newId() {
        return UuidCreator.getTimeOrderedEpoch();
    }

    /**
     * 【辅助方法】：插入媒体文件记录。
     */
    private UUID mediaFile(UUID owner, String mimeType, boolean deleted) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO media_file (id, owner_user_id, storage_key, mime_type, byte_size,
                                        created_at, updated_at, deleted_at)
                VALUES (?, ?, ?, ?, 12, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3), ?)
                """, bytes(id), bytes(owner), "customer-media/" + id,
                mimeType, deleted ? new java.sql.Timestamp(System.currentTimeMillis()) : null);
        return id;
    }

    /**
     * 【辅助方法】：登记具备独立身份的测试用户。
     */
    private UUID user(String username) {
        UUID id = newId();
        jdbc.update("""
                INSERT INTO app_user (id, username, password_hash, nickname, created_at, updated_at)
                VALUES (?, ?, 'unused', ?, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                """, bytes(id), username + "-" + id, username);
        return id;
    }

    /**
     * 【辅助方法】：将 UUID 转换为 16 字节数组。
     */
    private static byte[] bytes(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }
}

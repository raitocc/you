package com.you.youbackend.media;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.node.ObjectNode;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** MEDIA-CREATE-UPLOAD 申请图片上传地址 */
class CreateUploadCustomerTest extends MediaCustomerTestSupport {
    /**
     * 已登录用户提交有效的 JPEG 图片信息时，申请图片上传地址，成功
     */
    @Test
    void shouldCreateJpegUploadUrlWhenRequestIsValid() throws Exception {
        success(createUpload(a, 204800, "image/jpeg")).andExpectAll(
                jsonPath("$.data.fileId").isString(),
                jsonPath("$.data.url").isString());
    }

    /**
     * 已登录用户分别提交 PNG、JPEG 和 WebP 图片信息时，申请图片上传地址，成功
     */
    @Test
    void shouldCreateUploadUrlWhenImageTypeIsSupported() throws Exception {
        ResultActions png = success(createUpload(a, 1024, "image/png"));
        ResultActions jpeg = success(createUpload(a, 1024, "image/jpeg"));
        ResultActions webp = success(createUpload(a, 1024, "image/webp"));

        png.andExpectAll(jsonPath("$.data.fileId").isString(), jsonPath("$.data.url").isString());
        jpeg.andExpectAll(jsonPath("$.data.fileId").isString(), jsonPath("$.data.url").isString());
        webp.andExpectAll(jsonPath("$.data.fileId").isString(), jsonPath("$.data.url").isString());

        Set<UUID> fileIds = new HashSet<>();
        fileIds.add(fileId(png));
        fileIds.add(fileId(jpeg));
        fileIds.add(fileId(webp));
        org.junit.jupiter.api.Assertions.assertEquals(3, fileIds.size());
    }

    /**
     * 图片大小恰好为十兆字节时，申请图片上传地址，成功
     */
    @Test
    void shouldAcceptUploadSizeWhenItReachesMaximum() throws Exception {
        success(createUpload(a, 10485760, "image/png")).andExpectAll(
                jsonPath("$.data.fileId").isString(),
                jsonPath("$.data.url").isString());
    }

    /**
     * 图片大小为零或超过十兆字节时，申请图片上传地址，失败
     */
    @Test
    void shouldRejectUploadRequestWhenByteSizeIsOutOfRange() throws Exception {
        error(createUpload(a, 0, "image/png"), 400, "INVALID_ARGUMENT");
        error(createUpload(a, 10485761, "image/png"), 400, "INVALID_ARGUMENT");
    }

    /**
     * 图片大小或图片类型缺失时，申请图片上传地址，失败
     */
    @Test
    void shouldRejectUploadRequestWhenRequiredFieldIsMissing() throws Exception {
        ObjectNode missingSize = json.createObjectNode().put("mimeType", "image/png");
        ObjectNode missingType = json.createObjectNode().put("byteSize", 1024);

        error(createUpload(a, missingSize), 400, "INVALID_ARGUMENT");
        error(createUpload(a, missingType), 400, "INVALID_ARGUMENT");
    }

    /**
     * 提交不支持的图片类型时，申请图片上传地址，失败
     */
    @Test
    void shouldRejectUploadRequestWhenMimeTypeIsUnsupported() throws Exception {
        error(createUpload(a, 1024, "image/gif"), 400, "INVALID_REQUEST_BODY");
    }

    /**
     * 请求体不是合法 JSON 时，申请图片上传地址，失败
     */
    @Test
    void shouldRejectUploadRequestWhenBodyIsMalformed() throws Exception {
        error(createUploadRaw(a, "not-json"), 400, "INVALID_REQUEST_BODY");
    }

    /**
     * 用户未登录时，申请图片上传地址，失败
     */
    @Test
    void shouldRejectUploadRequestWhenUserIsUnauthenticated() throws Exception {
        error(createUpload(null, 1024, "image/png"), 401, "UNAUTHORIZED");
    }
}

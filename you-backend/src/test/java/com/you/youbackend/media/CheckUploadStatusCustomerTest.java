package com.you.youbackend.media;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** MEDIA-UPLOAD-STATUS 查询图片上传就绪状态 */
class CheckUploadStatusCustomerTest extends MediaCustomerTestSupport {
    /**
     * 当前用户查询本人已登记的有效图片时，查询图片上传就绪状态，成功
     */
    @Test
    void shouldReturnReadyWhenOwnedImageIsRegistered() throws Exception {
        UUID image = image(a);

        browseUploadStatus(a, image).andExpectAll(
                jsonPath("$.data.fileId").value(image.toString()),
                jsonPath("$.data.ready").value(true));
    }

    /**
     * 图片仅申请了上传地址、尚未完成登记时，查询图片上传就绪状态，成功
     */
    @Test
    void shouldReturnNotReadyWhenUploadHasNotBeenRegistered() throws Exception {
        ResultActions upload = success(createUpload(a, 1024, "image/png"));
        UUID fileId = fileId(upload);

        browseUploadStatus(a, fileId).andExpectAll(
                jsonPath("$.data.fileId").value(fileId.toString()),
                jsonPath("$.data.ready").value(false));
    }

    /**
     * 当前用户查询他人登记的图片时，查询图片上传就绪状态，成功
     */
    @Test
    void shouldReturnNotReadyWhenImageBelongsToAnotherUser() throws Exception {
        UUID image = image(a);

        browseUploadStatus(b, image).andExpectAll(
                jsonPath("$.data.fileId").value(image.toString()),
                jsonPath("$.data.ready").value(false));
    }

    /**
     * 当前用户查询已删除的本人图片时，查询图片上传就绪状态，成功
     */
    @Test
    void shouldReturnNotReadyWhenImageHasBeenDeleted() throws Exception {
        UUID image = deletedImage(a);

        browseUploadStatus(a, image).andExpectAll(
                jsonPath("$.data.fileId").value(image.toString()),
                jsonPath("$.data.ready").value(false));
    }

    /**
     * 当前用户查询类型不合法的文件时，查询图片上传就绪状态，成功
     */
    @Test
    void shouldReturnNotReadyWhenImageTypeIsUnsupported() throws Exception {
        UUID file = failedImage(a);

        browseUploadStatus(a, file).andExpectAll(
                jsonPath("$.data.fileId").value(file.toString()),
                jsonPath("$.data.ready").value(false));
    }

    /**
     * 当前用户查询不存在的文件时，查询图片上传就绪状态，成功
     */
    @Test
    void shouldReturnNotReadyWhenFileIsUnknown() throws Exception {
        UUID fileId = UUID.fromString("019a48d0-0000-7000-8000-000000000099");

        browseUploadStatus(a, fileId).andExpectAll(
                jsonPath("$.data.fileId").value(fileId.toString()),
                jsonPath("$.data.ready").value(false));
    }

    /**
     * 用户未登录时，查询图片上传就绪状态，失败
     */
    @Test
    void shouldRejectUploadStatusWhenUserIsUnauthenticated() throws Exception {
        error(uploadStatus(null, newId()), 401, "UNAUTHORIZED");
    }

    /**
     * 文件标识不是合法 UUID 时，查询图片上传就绪状态，失败
     */
    @Test
    void shouldRejectUploadStatusWhenFileIdIsInvalid() throws Exception {
        error(uploadStatusRaw(a, "not-a-uuid"), 400, "INVALID_ARGUMENT");
    }
}

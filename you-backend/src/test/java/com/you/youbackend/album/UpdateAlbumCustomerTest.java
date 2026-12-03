package com.you.youbackend.album;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.node.ObjectNode;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** ALBUM-UPDATE 编辑时光信息 */
class UpdateAlbumCustomerTest extends AlbumCustomerTestSupport {
    /**
     * 时光所有者修改名称、介绍和封面时，保存时光信息，成功
     */
    @Test
    void shouldSaveDisplayInfoWhenOwnerUpdatesCompleteFields() throws Exception {
        UUID oldCover = image(a);
        UUID newCover = image(a);
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", "旧的介绍", oldCover, CREATED_AT, false, first, second);

        ResultActions result = success(updateAlbum(a, target, "海边旅行", "新的介绍", newCover));
        result.andExpectAll(
                jsonPath("$.data.name").value("海边旅行"),
                jsonPath("$.data.description").value("新的介绍"),
                jsonPath("$.data.coverFileId").value(newCover.toString()),
                jsonPath("$.data.organizeMode").value("manual"),
                jsonPath("$.data.momentCount").value(2));
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("海边旅行"),
                jsonPath("$.data.description").value("新的介绍"),
                jsonPath("$.data.coverFileId").value(newCover.toString()),
                jsonPath("$.data.momentCount").value(2));
        browseAlbums(a).andExpectAll(
                jsonPath("$.data.items[0].id").value(target.toString()),
                jsonPath("$.data.items[0].name").value("海边旅行"),
                jsonPath("$.data.items[0].coverUrl", containsString(newCover.toString())));
    }

    /**
     * 时光所有者清空介绍和封面时，保存时光信息，成功
     */
    @Test
    void shouldClearDescriptionAndCoverWhenOwnerSubmitsNull() throws Exception {
        UUID cover = image(a);
        UUID target = album(a, "旅行记录", "旧的介绍", cover, CREATED_AT, false);

        ResultActions result = success(updateAlbum(a, target, "旅行记录", null, null));
        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.coverFileId").value(nullValue()));
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.coverFileId").value(nullValue()),
                jsonPath("$.data.momentCount").value(0));
    }

    /**
     * 时光所有者只修改展示信息时，保存时光信息，成功
     */
    @Test
    void shouldKeepTimelineUnchangedWhenOwnerOnlyUpdatesInfo() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first, second);

        success(updateAlbum(a, target, "旅行记录（新）", "补充介绍", null))
                .andExpectAll(jsonPath("$.data.momentCount").value(2));
        ids(browseAlbumMoments(a, target), "id", first, second);
    }

    /**
     * 时光名称修改为空白时，保存时光信息，失败
     */
    @Test
    void shouldRejectUpdateWhenNameIsBlank() throws Exception {
        UUID target = album(a, "旅行记录", "旧的介绍", null, CREATED_AT, false);

        error(updateAlbum(a, target, "   ", "新的介绍", null), 400, "INVALID_ARGUMENT");
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 提交修改时光信息时缺少介绍字段，保存时光信息，失败
     */
    @Test
    void shouldRejectUpdateWhenDescriptionIsMissing() throws Exception {
        UUID target = album(a, "旅行记录", "旧的介绍", null, CREATED_AT, false);
        ObjectNode body = json.createObjectNode()
                .put("name", "海边旅行")
                .putNull("coverFileId");

        error(updateAlbum(a, target, body), 400, "INVALID_REQUEST_BODY");
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 提交修改时光信息时缺少封面字段，保存时光信息，失败
     */
    @Test
    void shouldRejectUpdateWhenCoverIsMissing() throws Exception {
        UUID cover = image(a);
        UUID target = album(a, "旅行记录", "旧的介绍", cover, CREATED_AT, false);
        ObjectNode body = json.createObjectNode()
                .put("name", "海边旅行")
                .put("description", "新的介绍");

        error(updateAlbum(a, target, body), 400, "INVALID_REQUEST_BODY");
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"),
                jsonPath("$.data.coverFileId").value(cover.toString()));
    }

    /**
     * 非所有者修改他人时光信息时，保存时光信息，失败
     */
    @Test
    void shouldRejectUpdateWhenReaderIsNotOwner() throws Exception {
        UUID target = album(a, "旅行记录", "旧的介绍", null, CREATED_AT, false);

        error(updateAlbum(b, target, "被改名的时光", "被改写的介绍", null), 403, "FORBIDDEN");
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 提交的替换封面不可用时，保存时光信息，失败
     */
    @Test
    void shouldKeepPriorInfoWhenReplacementCoverIsUnavailable() throws Exception {
        UUID oldCover = image(a);
        UUID failed = failedImage(a);
        UUID target = album(a, "旅行记录", "旧的介绍", oldCover, CREATED_AT, false);

        error(updateAlbum(a, target, "海边旅行", "新的介绍", failed), 400, "FILE_NOT_USABLE");
        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"),
                jsonPath("$.data.coverFileId").value(oldCover.toString()));
    }

    /**
     * 时光已被所有者删除时，再次修改时光信息，失败
     */
    @Test
    void shouldRejectUpdateWhenAlbumIsDeleted() throws Exception {
        UUID target = album(a, "已删除时光", null, null, CREATED_AT, true);

        error(updateAlbum(a, target, "尝试恢复", null, null), 404, "ALBUM_NOT_FOUND");
    }

    /**
     * 用户未登录时，修改自己的时光信息，失败
     */
    @Test
    void shouldRejectUpdateWhenUserIsUnauthenticated() throws Exception {
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false);

        error(updateAlbum(null, target, "海边旅行", null, null), 401, "UNAUTHORIZED");
    }
}

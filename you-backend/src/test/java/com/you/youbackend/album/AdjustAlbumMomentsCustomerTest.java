package com.you.youbackend.album;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** ALBUM-ADJUST-MOMENTS 调整时光内容 */
class AdjustAlbumMomentsCustomerTest extends AlbumCustomerTestSupport {
    /**
     * 时光所有者选择本人有效瞬间加入时光时，调整时光内容，成功
     */
    @Test
    void shouldAddSelectedMomentsWhenOwnerAddsThemToAlbum() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID third = moment(a, "第三天", "2026-11-20T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first);

        success(addAlbumMoments(a, target, second, third))
                .andExpectAll(jsonPath("$.data.momentCount").value(3));
        ids(browseAlbumMoments(a, target), "id", first, second, third);
    }

    /**
     * 加入已存在于时光和重复提交的瞬间时，调整时光内容，成功
     */
    @Test
    void shouldKeepSingleReferenceWhenAddingExistingAndRepeatedMoments() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first);

        success(addAlbumMoments(a, target, second, second, first))
                .andExpectAll(jsonPath("$.data.momentCount").value(2));
        ids(browseAlbumMoments(a, target), "id", first, second);
    }

    /**
     * 瞬间已属于另一个时光时，加入当前时光，成功
     */
    @Test
    void shouldAllowSameMomentInMultipleAlbumsWhenAdding() throws Exception {
        UUID shared = moment(a, "共同的照片", "2026-11-18T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false);
        UUID other = album(a, "年度记录", null, null, CREATED_AT, false, shared);

        success(addAlbumMoments(a, target, shared))
                .andExpectAll(jsonPath("$.data.momentCount").value(1));
        browseAlbumDetail(a, other).andExpectAll(jsonPath("$.data.momentCount").value(1));
        ids(browseAlbumMoments(a, target), "id", shared);
    }

    /**
     * 批量加入的瞬间中包含非本人发布的瞬间时，调整时光内容，失败
     */
    @Test
    void shouldRejectWholeAdditionWhenAnyMomentIsNotOwned() throws Exception {
        UUID owned = moment(a, "本人的记录", "2026-11-18T10:00:00Z");
        UUID other = moment(b, "他人的记录", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, owned);

        error(addAlbumMoments(a, target, owned, other), 400, "INVALID_ARGUMENT");
        browseAlbumDetail(a, target).andExpectAll(jsonPath("$.data.momentCount").value(1));
        ids(browseAlbumMoments(a, target), "id", owned);
    }

    /**
     * 批量加入的瞬间中包含已删除的瞬间时，调整时光内容，失败
     */
    @Test
    void shouldRejectWholeAdditionWhenAnyMomentIsDeleted() throws Exception {
        UUID active = moment(a, "仍然有效", "2026-11-18T10:00:00Z");
        UUID deleted = moment(a, "已删除的记录", "2026-11-19T10:00:00Z", CREATED_AT, true);
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false);

        error(addAlbumMoments(a, target, active, deleted), 400, "INVALID_ARGUMENT");
        browseAlbumDetail(a, target).andExpectAll(jsonPath("$.data.momentCount").value(0));
        browseAlbumMoments(a, target).andExpectAll(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 时光所有者移出部分瞬间时，调整时光内容，成功
     */
    @Test
    void shouldRemoveOnlySelectedMomentsWhenOwnerAdjustsContent() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID third = moment(a, "第三天", "2026-11-20T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first, second, third);

        success(removeAlbumMoments(a, target, second))
                .andExpectAll(jsonPath("$.data.momentCount").value(2));
        ids(browseAlbumMoments(a, target), "id", first, third);
        ids(browseYours(a), "id", third, second, first);
    }

    /**
     * 移出未加入当前时光的瞬间时，调整时光内容，成功
     */
    @Test
    void shouldKeepAlbumUnchangedWhenRemovingMomentNotInAlbum() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first);

        success(removeAlbumMoments(a, target, second))
                .andExpectAll(jsonPath("$.data.momentCount").value(1));
        ids(browseAlbumMoments(a, target), "id", first);
    }

    /**
     * 瞬间移出时光后再次加入时，调整时光内容，成功
     */
    @Test
    void shouldRestoreMomentWhenRemovedMomentIsAddedAgain() throws Exception {
        UUID momentId = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, momentId);

        success(removeAlbumMoments(a, target, momentId))
                .andExpectAll(jsonPath("$.data.momentCount").value(0));
        success(addAlbumMoments(a, target, momentId))
                .andExpectAll(jsonPath("$.data.momentCount").value(1));
        ids(browseAlbumMoments(a, target), "id", momentId);
    }

    /**
     * 非所有者调整他人时光内容时，添加或移出瞬间，失败
     */
    @Test
    void shouldRejectAdjustmentWhenReaderIsNotOwner() throws Exception {
        UUID owned = moment(a, "他人的记录", "2026-11-18T10:00:00Z");
        UUID other = moment(b, "自己的记录", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, owned);

        error(addAlbumMoments(b, target, other), 403, "FORBIDDEN");
        error(removeAlbumMoments(b, target, owned), 403, "FORBIDDEN");
        ids(browseAlbumMoments(a, target), "id", owned);
    }

    /**
     * 时光已被删除时，所有者调整时光内容，失败
     */
    @Test
    void shouldRejectAdjustmentWhenAlbumIsDeleted() throws Exception {
        UUID momentId = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID target = album(a, "已删除时光", null, null, CREATED_AT, true);

        error(addAlbumMoments(a, target, momentId), 404, "ALBUM_NOT_FOUND");
        error(removeAlbumMoments(a, target, momentId), 404, "ALBUM_NOT_FOUND");
    }

    /**
     * 用户未登录时，调整自己的时光内容，失败
     */
    @Test
    void shouldRejectAdjustmentWhenUserIsUnauthenticated() throws Exception {
        UUID momentId = moment(a, "第一天");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false);

        error(addAlbumMoments(null, target, momentId), 401, "UNAUTHORIZED");
    }
}

package com.you.youbackend.album;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** ALBUM-DELETE 删除时光 */
class DeleteAlbumCustomerTest extends AlbumCustomerTestSupport {
    /**
     * 时光所有者删除包含瞬间的时光时，删除时光，成功
     */
    @Test
    void shouldDeleteAlbumAndKeepMomentsWhenOwnerDeletesIt() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first, second);
        UUID other = album(a, "年度记录", null, null, CREATED_AT, false, second);

        success(deleteAlbum(a, target));
        ids(browseAlbums(a), "id", other);
        error(albumDetail(a, target), 404, "ALBUM_NOT_FOUND");
        error(albumMoments(a, target), 404, "ALBUM_NOT_FOUND");
        ids(browseYours(a), "id", second, first);
        browseAlbumDetail(a, other).andExpectAll(jsonPath("$.data.momentCount").value(1));
        ids(browseAlbumMoments(a, other), "id", second);
    }

    /**
     * 时光已被删除时，所有者重试删除同一时光，成功
     */
    @Test
    void shouldKeepStateUnchangedWhenOwnerRetriesDeletion() throws Exception {
        UUID momentId = moment(a, "保留的记录", "2026-11-18T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, momentId);

        success(deleteAlbum(a, target));
        success(deleteAlbum(a, target));
        ids(browseAlbums(a), "id");
        ids(browseYours(a), "id", momentId);
    }

    /**
     * 非所有者删除他人时光时，删除时光，失败
     */
    @Test
    void shouldRejectDeletionWhenReaderIsNotOwner() throws Exception {
        UUID momentId = moment(a, "他人的记录", "2026-11-18T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, momentId);

        error(deleteAlbum(b, target), 403, "FORBIDDEN");
        ids(browseAlbums(a), "id", target);
        ids(browseAlbumMoments(a, target), "id", momentId);
    }

    /**
     * 时光已分享到圈子时，所有者删除该时光，成功
     */
    @Test
    void shouldWithdrawCircleShareWhenSharedAlbumIsDeleted() throws Exception {
        UUID circleId = circle(a, a, b);
        UUID momentId = moment(a, "旅行照片", "2026-11-18T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, momentId);
        circleShare(circleId, a, "album", target, SHARED_AT, b);

        browseCircleShares(b, circleId).andExpectAll(
                jsonPath("$.data.items[*].objectId", contains(target.toString())),
                jsonPath("$.data.items[*].objectType", contains("album")));
        success(deleteAlbum(a, target));
        browseCircleShares(b, circleId).andExpect(jsonPath("$.data.items").isEmpty());
        browseRelated(b).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户未登录时，删除自己的时光，失败
     */
    @Test
    void shouldRejectDeletionWhenUserIsUnauthenticated() throws Exception {
        UUID momentId = moment(a, "保留的记录");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, momentId);

        error(deleteAlbum(null, target), 401, "UNAUTHORIZED");
    }
}

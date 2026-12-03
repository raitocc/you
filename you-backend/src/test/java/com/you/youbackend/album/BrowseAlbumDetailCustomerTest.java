package com.you.youbackend.album;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** ALBUM-BROWSE-DETAIL 查看时光详情 */
class BrowseAlbumDetailCustomerTest extends AlbumCustomerTestSupport {
    /**
     * 时光所有者打开包含多个瞬间的时光时，查看时光信息和时光线，成功
     */
    @Test
    void shouldShowAlbumInfoAndOrderedTimelineWhenOwnerOpensAlbum() throws Exception {
        UUID cover = image(a);
        UUID secondDay = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID firstDay = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID thirdDay = moment(a, "第三天", "2026-11-20T10:00:00Z");
        UUID target = album(a, "旅行记录", "三天的旅行", cover, CREATED_AT, false,
                secondDay, firstDay, thirdDay);

        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.id").value(target.toString()),
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的旅行"),
                jsonPath("$.data.coverFileId").value(cover.toString()),
                jsonPath("$.data.organizeMode").value("manual"),
                jsonPath("$.data.momentCount").value(3));

        ResultActions timeline = browseAlbumMoments(a, target);
        ids(timeline, "id", firstDay, secondDay, thirdDay);
        timeline.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 时光尚未加入任何瞬间时，所有者查看时光详情，成功
     */
    @Test
    void shouldReturnEmptyTimelineWhenAlbumHasNoMoments() throws Exception {
        UUID target = album(a, "空时光", null, null, CREATED_AT, false);

        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.name").value("空时光"),
                jsonPath("$.data.momentCount").value(0));
        browseAlbumMoments(a, target).andExpectAll(
                jsonPath("$.data.items").isEmpty(),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 时光中包含已删除瞬间时，所有者查看时光详情，成功
     */
    @Test
    void shouldExcludeDeletedMomentAndKeepCountConsistentWhenOwnerOpensAlbum() throws Exception {
        UUID kept = moment(a, "仍然有效", "2026-11-18T10:00:00Z");
        UUID deleted = moment(a, "已删除的记录", "2026-11-19T10:00:00Z");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, kept, deleted);

        deleteMoment(a, deleted);

        browseAlbumDetail(a, target).andExpectAll(
                jsonPath("$.data.momentCount").value(1));
        ids(browseAlbumMoments(a, target), "id", kept);
        browseAlbums(a).andExpectAll(
                jsonPath("$.data.items[0].id").value(target.toString()),
                jsonPath("$.data.items[0].momentCount").value(1));
    }

    /**
     * 多个瞬间记忆时间相同时，按游标继续浏览时光线，成功
     */
    @Test
    void shouldContinueTimelineWithoutDuplicatesWhenMemoryTimesAreEqual() throws Exception {
        UUID first = moment(a, "较小 ID", "2026-11-20T10:00:00Z", "2026-11-21T10:00:00Z", false);
        UUID second = moment(a, "中间 ID", "2026-11-20T10:00:00Z", "2026-11-21T10:00:00Z", false);
        UUID third = moment(a, "较大 ID", "2026-11-20T10:00:00Z", "2026-11-21T10:00:00Z", false);
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, first, second, third);

        ResultActions firstPage = browseAlbumMoments(a, target, 2, null);
        ids(firstPage, "id", first, second);
        firstPage.andExpectAll(
                jsonPath("$.data.hasMore").value(true),
                jsonPath("$.data.nextCursor").isMap());

        JsonNode cursor = data(firstPage).path("nextCursor");
        ResultActions secondPage = browseAlbumMoments(a, target, 2, cursor);
        ids(secondPage, "id", third);
        secondPage.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 非所有者按时光标识打开他人时光时，查看时光详情，失败
     */
    @Test
    void shouldDenyAlbumDetailWhenReaderIsNotOwner() throws Exception {
        UUID shared = moment(a, "他人的记录");
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false, shared);

        error(albumDetail(b, target), 403, "FORBIDDEN");
        error(albumMoments(b, target), 403, "FORBIDDEN");
    }

    /**
     * 时光已被所有者删除时，所有者查看该时光详情，失败
     */
    @Test
    void shouldDenyAlbumDetailWhenAlbumIsDeleted() throws Exception {
        UUID target = album(a, "已删除时光", null, null, CREATED_AT, true);

        error(albumDetail(a, target), 404, "ALBUM_NOT_FOUND");
        error(albumMoments(a, target), 404, "ALBUM_NOT_FOUND");
    }

    /**
     * 用户未登录时，查看时光详情，失败
     */
    @Test
    void shouldRejectBrowsingAlbumDetailWhenUserIsUnauthenticated() throws Exception {
        UUID target = album(a, "旅行记录", null, null, CREATED_AT, false);

        error(albumDetail(null, target), 401, "UNAUTHORIZED");
    }
}

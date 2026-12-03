package com.you.youbackend.album;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** ALBUM-BROWSE 浏览时光 */
class BrowseAlbumsCustomerTest extends AlbumCustomerTestSupport {
    /**
     * 用户拥有多个时光时，浏览本人时光列表，成功
     */
    @Test
    void shouldListOnlyOwnActiveAlbumsWhenUserOpensAlbumList() throws Exception {
        UUID first = album(a, "旅行记录", null, null, "2026-11-20T10:00:00Z", false);
        UUID second = album(a, "日常记录", null, null, "2026-11-21T10:00:00Z", false);
        album(b, "他人时光", null, null, "2026-11-22T10:00:00Z", false);
        album(a, "已删除时光", null, null, "2026-11-23T10:00:00Z", true);

        ResultActions list = browseAlbums(a);
        ids(list, "id", second, first);
        list.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 时光包含有效瞬间和封面时，浏览本人时光列表并查看卡片摘要，成功
     */
    @Test
    void shouldShowCoverAndValidMomentCountWhenAlbumCardIsLoaded() throws Exception {
        UUID cover = image(a);
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID deleted = moment(a, "已删除的记录", "2026-11-20T10:00:00Z");
        UUID target = album(a, "海边旅行", null, cover, CREATED_AT, false, first, second, deleted);

        deleteMoment(a, deleted);

        browseAlbums(a).andExpectAll(
                jsonPath("$.data.items[0].id").value(target.toString()),
                jsonPath("$.data.items[0].name").value("海边旅行"),
                jsonPath("$.data.items[0].coverUrl", containsString(cover.toString())),
                jsonPath("$.data.items[0].momentCount").value(2),
                jsonPath("$.data.items[0].organizeMode").value("manual"));
    }

    /**
     * 创建时间相同的多个时光跨页浏览时，按游标继续浏览本人时光列表，成功
     */
    @Test
    void shouldContinueByCreationOrderWhenCreationTimesAreEqual() throws Exception {
        UUID first = album(a, "较早创建", null, null, "2026-11-21T10:00:00Z", false);
        UUID second = album(a, "较小 ID", null, null, "2026-11-21T10:00:00Z", false);
        UUID third = album(a, "较大 ID", null, null, "2026-11-21T10:00:00Z", false);

        ResultActions firstPage = browseAlbums(a, 2, null);
        ids(firstPage, "id", third, second);
        firstPage.andExpectAll(
                jsonPath("$.data.hasMore").value(true),
                jsonPath("$.data.nextCursor").isMap());

        JsonNode cursor = data(firstPage).path("nextCursor");
        ResultActions secondPage = browseAlbums(a, 2, cursor);
        ids(secondPage, "id", first);
        secondPage.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户没有有效时光时，浏览本人时光列表，成功
     */
    @Test
    void shouldReturnEmptyListWhenUserHasNoActiveAlbum() throws Exception {
        album(a, "已删除时光", null, null, CREATED_AT, true);

        ResultActions list = browseAlbums(a);
        list.andExpectAll(
                jsonPath("$.data.items").isEmpty(),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户未登录时，浏览本人时光列表，失败
     */
    @Test
    void shouldRejectBrowsingAlbumsWhenUserIsUnauthenticated() throws Exception {
        error(albums(null), 401, "UNAUTHORIZED");
    }
}

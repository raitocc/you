package com.you.youbackend.album;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** ALBUM-CREATE 手动创建时光 */
class CreateAlbumCustomerTest extends AlbumCustomerTestSupport {
    /**
     * 用户已登录时，不选择任何瞬间创建空时光，成功
     */
    @Test
    void shouldCreateEmptyAlbumWhenNoMomentIsSelected() throws Exception {
        ResultActions result = created(createAlbum(a, "周末散步", null, null));

        result.andExpectAll(
                jsonPath("$.data.name").value("周末散步"),
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.coverFileId").value(nullValue()),
                jsonPath("$.data.organizeMode").value("manual"),
                jsonPath("$.data.momentCount").value(0));
        ids(browseAlbums(a), "id", albumId(result));
    }

    /**
     * 用户已登录并选择本人有效瞬间和封面时，手动创建时光，成功
     */
    @Test
    void shouldCreateAlbumWithSelectedMomentsAndCoverWhenInputIsValid() throws Exception {
        UUID cover = image(a);
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");

        ResultActions result = created(createAlbum(a, "旅行记录", "三天的旅行", cover, second, first));
        UUID album = albumId(result);

        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的旅行"),
                jsonPath("$.data.coverFileId").value(cover.toString()),
                jsonPath("$.data.organizeMode").value("manual"),
                jsonPath("$.data.momentCount").value(2));
        browseAlbumDetail(a, album).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的旅行"),
                jsonPath("$.data.coverFileId").value(cover.toString()),
                jsonPath("$.data.momentCount").value(2));
        ids(browseAlbumMoments(a, album), "id", first, second);
    }

    /**
     * 用户重复选择同一瞬间时，手动创建时光，成功
     */
    @Test
    void shouldKeepSingleReferenceWhenSameMomentIsSelectedMoreThanOnce() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");

        ResultActions result = created(createAlbum(a, "旅行记录", null, null, second, second, first));
        UUID album = albumId(result);

        result.andExpectAll(jsonPath("$.data.momentCount").value(2));
        ResultActions timeline = browseAlbumMoments(a, album);
        ids(timeline, "id", first, second);
        timeline.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户已有同名时光时，再创建同名时光，成功
     */
    @Test
    void shouldAllowDuplicateNameWhenUserAlreadyHasSameNamedAlbum() throws Exception {
        UUID existing = album(a, "旅行记录", null, null, "2026-11-20T10:00:00Z", false);

        ResultActions result = created(createAlbum(a, "旅行记录", null, null));

        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.organizeMode").value("manual"),
                jsonPath("$.data.momentCount").value(0));
        ids(browseAlbums(a), "id", albumId(result), existing);
    }

    /**
     * 时光名称为空白时，手动创建时光，失败
     */
    @Test
    void shouldRejectCreationWhenNameIsBlank() throws Exception {
        error(createAlbum(a, "   ", null, null), 400, "INVALID_ARGUMENT");
        ids(browseAlbums(a), "id");
    }

    /**
     * 选择的瞬间不属于当前用户时，手动创建时光，失败
     */
    @Test
    void shouldRejectCreationWhenSelectedMomentIsNotOwned() throws Exception {
        UUID other = moment(b, "别人的瞬间");

        error(createAlbum(a, "旅行记录", null, null, other), 400, "INVALID_ARGUMENT");
        ids(browseAlbums(a), "id");
    }

    /**
     * 选择的瞬间已被作者删除时，手动创建时光，失败
     */
    @Test
    void shouldRejectCreationWhenSelectedMomentIsDeleted() throws Exception {
        UUID deleted = moment(a, "已删除的记录", MEMORY_TIME, CREATED_AT, true);

        error(createAlbum(a, "旅行记录", null, null, deleted), 400, "INVALID_ARGUMENT");
        ids(browseAlbums(a), "id");
    }

    /**
     * 封面图片上传失败时，手动创建时光，失败
     */
    @Test
    void shouldRejectCreationWhenCoverIsUnavailable() throws Exception {
        UUID failed = failedImage(a);

        error(createAlbum(a, "旅行记录", null, failed), 400, "FILE_NOT_USABLE");
        ids(browseAlbums(a), "id");
    }

    /**
     * 用户未登录时，手动创建时光，失败
     */
    @Test
    void shouldRejectCreationWhenUserIsUnauthenticated() throws Exception {
        error(createAlbum(null, "旅行记录", null, null), 401, "UNAUTHORIZED");
    }
}

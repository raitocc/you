package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-BROWSE-SHARE 查看圈子分享 */
class BrowseCircleShareDetailCustomerTest extends CircleCustomerTestSupport {
    /**
     * 圈子成员打开圈内瞬间分享时，查看原瞬间完整内容，成功
     */
    @Test
    void shouldShowFullMomentWhenMemberOpensMomentShare() throws Exception {
        UUID avatar = image(a);
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "江边", "一起看展后沿江散步", "2026-11-18T10:00:00Z",
                List.of(avatar), List.of("散步", "展览"), "HAPPY");
        UUID s1 = circleShare(c1, b, "moment", m1, "2026-11-20T10:00:00Z", false);

        browseCircleShareMoment(a, c1, s1).andExpectAll(
                jsonPath("$.data.id").value(m1.toString()),
                jsonPath("$.data.author.id").value(b.toString()),
                jsonPath("$.data.title").value("江边"),
                jsonPath("$.data.body").value("一起看展后沿江散步"),
                jsonPath("$.data.images[0].fileId").value(avatar.toString()),
                jsonPath("$.data.tags[*]", contains("散步", "展览")),
                jsonPath("$.data.mood").value("HAPPY"));
    }

    /**
     * 圈子成员打开圈内时光分享时，查看时光信息和其中有效瞬间，成功
     */
    @Test
    void shouldShowAlbumAndValidTimelineWhenMemberOpensAlbumShare() throws Exception {
        UUID avatar = image(a);
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "第一天", "2026-11-18T10:00:00Z");
        moment(b, "已删除的记录", "2026-11-19T10:00:00Z", CREATED_AT, true);
        UUID al1 = album(b, "旅行时光", "三天的旅行", avatar, m1);
        UUID s1 = circleShare(c1, b, "album", al1, "2026-11-20T10:00:00Z", false);

        browseCircleShareAlbum(a, c1, s1).andExpectAll(
                jsonPath("$.data.id").value(al1.toString()),
                jsonPath("$.data.name").value("旅行时光"),
                jsonPath("$.data.description").value("三天的旅行"),
                jsonPath("$.data.coverFileId").value(avatar.toString()),
                jsonPath("$.data.organizeMode").value("manual"),
                jsonPath("$.data.momentCount").value(1));

        ResultActions timeline = browseCircleShareAlbumMoments(a, c1, s1);
        ids(timeline, "id", m1);
        timeline.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());

        browseCircleShareAlbumMoment(a, c1, s1, m1).andExpectAll(
                jsonPath("$.data.id").value(m1.toString()),
                jsonPath("$.data.author.id").value(b.toString()),
                jsonPath("$.data.body").value("第一天"));
    }

    /**
     * 圈子分享已撤回时，成员打开该分享，失败
     */
    @Test
    void shouldDenyShareWhenItHasBeenWithdrawn() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "已撤回的分享");
        UUID s1 = circleShare(c1, b, "moment", m1, SHARED_AT, true);

        error(circleShareMoment(a, c1, s1), 404, "SHARE_NOT_FOUND");
    }

    /**
     * 圈内分享的原瞬间已删除时，成员打开该分享，失败
     */
    @Test
    void shouldDenyShareWhenSourceMomentIsDeleted() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "已删除的原瞬间", MEMORY_TIME, CREATED_AT, true);
        UUID s1 = circleShare(c1, b, "moment", m1);

        error(circleShareMoment(a, c1, s1), 404, "SHARE_NOT_FOUND");
    }

    /**
     * 分享者已退出圈子时，成员打开其圈内分享，失败
     */
    @Test
    void shouldDenyShareWhenSharerHasLeftCircle() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).leftMembers(b).create();
        UUID m1 = moment(b, "分享者已退出");
        UUID s1 = circleShare(c1, b, "moment", m1);

        error(circleShareMoment(a, c1, s1), 404, "SHARE_NOT_FOUND");
    }

    /**
     * 时光分享中的瞬间已被移出时光时，成员打开该瞬间，失败
     */
    @Test
    void shouldDenyAlbumMomentWhenMomentHasBeenRemovedFromAlbum() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID al1 = album(b, "旅行时光");
        UUID m1 = moment(b, "已移出的瞬间");
        UUID s1 = circleShare(c1, b, "album", al1);

        error(circleShareAlbumMoment(a, c1, s1, m1), 404, "SHARE_NOT_FOUND");
    }

    /**
     * 非成员打开圈内分享时，查看圈子分享，失败
     */
    @Test
    void shouldDenyShareWhenReaderIsNotMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "圈内分享");
        UUID s1 = circleShare(c1, b, "moment", m1);

        error(circleShareMoment(c, c1, s1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 成员退出圈子后再次打开原圈内分享时，查看圈子分享，失败
     */
    @Test
    void shouldDenyShareWhenReaderHasLeftCircle() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(a, b).create();
        UUID m1 = moment(a, "离开前可见");
        UUID s1 = circleShare(c1, a, "moment", m1);

        browseCircleShareMoment(a, c1, s1).andExpectAll(
                jsonPath("$.data.id").value(m1.toString()),
                jsonPath("$.data.body").value("离开前可见"));
        success(leaveCircle(a, c1));
        error(circleShareMoment(a, c1, s1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 用户未登录时，查看圈子分享，失败
     */
    @Test
    void shouldRejectBrowsingShareWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "圈内分享");
        UUID s1 = circleShare(c1, b, "moment", m1);

        error(circleShareMoment(null, c1, s1), 401, "UNAUTHORIZED");
    }
}

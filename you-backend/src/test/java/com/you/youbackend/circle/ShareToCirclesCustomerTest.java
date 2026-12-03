package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-SHARE 分享到多个圈子 */
class ShareToCirclesCustomerTest extends CircleCustomerTestSupport {
    /**
     * 瞬间作者同时是多个圈子的成员时，将瞬间分享到多个圈子，成功
     */
    @Test
    void shouldShareMomentToMultipleCirclesWhenUserIsMember() throws Exception {
        UUID c1 = circle(a, "圈子一").members(a).create();
        UUID c2 = circle(b, "圈子二").members(a, b).create();
        UUID m1 = moment(a, "一起看展", "2026-11-18T10:00:00Z");

        success(shareToCircles(a, "moment", m1, c1, c2));

        ResultActions first = browseCircleShares(a, c1);
        first.andExpectAll(
                jsonPath("$.data.items", hasSize(1)),
                jsonPath("$.data.items[0].objectId").value(m1.toString()));
        feedMomentIds(first, m1);

        ResultActions second = browseCircleShares(a, c2);
        second.andExpectAll(
                jsonPath("$.data.items", hasSize(1)),
                jsonPath("$.data.items[0].objectId").value(m1.toString()));
        feedMomentIds(second, m1);
    }

    /**
     * 时光所有者同时是多个圈子的成员时，将时光分享到多个圈子，成功
     */
    @Test
    void shouldShareAlbumToMultipleCirclesWhenUserIsOwner() throws Exception {
        UUID c1 = circle(a, "圈子一").members(a).create();
        UUID c2 = circle(b, "圈子二").members(a, b).create();
        UUID m1 = moment(a, "第一天");
        UUID al1 = album(a, "旅行时光", m1);

        success(shareToCircles(a, "album", al1, c1, c2));

        ResultActions first = browseCircleShares(a, c1);
        first.andExpectAll(
                jsonPath("$.data.items", hasSize(1)),
                jsonPath("$.data.items[0].objectId").value(al1.toString()));
        feedAlbumIds(first, al1);

        ResultActions second = browseCircleShares(a, c2);
        second.andExpectAll(
                jsonPath("$.data.items", hasSize(1)),
                jsonPath("$.data.items[0].objectId").value(al1.toString()));
        feedAlbumIds(second, al1);
    }

    /**
     * 瞬间已分享到同一圈子时，再次分享该瞬间到该圈子，成功
     */
    @Test
    void shouldKeepSingleShareWhenSameContentIsSharedAgain() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID m1 = moment(a, "共同的照片");
        UUID s1 = circleShare(c1, a, "moment", m1, "2026-11-21T10:00:00Z", false);

        success(shareToCircles(a, "moment", m1, c1));

        ResultActions feed = browseCircleShares(a, c1);
        feedShareIds(feed, s1);
        feed.andExpectAll(
                jsonPath("$.data.items[0].objectType").value("moment"),
                jsonPath("$.data.items[0].objectId").value(m1.toString()),
                jsonPath("$.data.items[0].sharedAt").value("2026-11-21T10:00:00Z"));
    }

    /**
     * 瞬间在该圈子的分享已撤回时，再次分享该瞬间，成功
     */
    @Test
    void shouldRestoreWithdrawnShareWhenContentIsSharedAgain() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID m1 = moment(a, "共同的照片");
        UUID s1 = circleShare(c1, a, "moment", m1, "2026-11-21T10:00:00Z", true);

        success(shareToCircles(a, "moment", m1, c1));

        ResultActions feed = browseCircleShares(a, c1);
        feedShareIds(feed, s1);
        feed.andExpectAll(
                jsonPath("$.data.items[0].objectType").value("moment"),
                jsonPath("$.data.items[0].objectId").value(m1.toString()),
                jsonPath("$.data.items[0].sharedAt").isString());
    }

    /**
     * 多个目标圈子中有一个不是本人所在的有效圈子时，分享瞬间到多个圈子，失败
     */
    @Test
    void shouldRejectWholeSharingWhenAnyTargetCircleIsUnavailable() throws Exception {
        UUID c1 = circle(a, "本人圈子").members(a).create();
        UUID c2 = circle(b, "他人圈子").members(b).create();
        UUID m1 = moment(a, "共同的照片");

        error(shareToCircles(a, "moment", m1, c1, c2), 404, "CIRCLE_NOT_FOUND");

        browseCircleShares(a, c1).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户分享他人发布的瞬间时，将瞬间分享到圈子，失败
     */
    @Test
    void shouldRejectSharingWhenUserIsNotContentOwner() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID m1 = moment(b, "他人的瞬间");

        error(shareToCircles(a, "moment", m1, c1), 403, "FORBIDDEN");

        browseCircleShares(a, c1).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 原瞬间已删除时，作者将瞬间分享到圈子，失败
     */
    @Test
    void shouldRejectSharingWhenSourceMomentIsDeleted() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID m1 = moment(a, "已删除的瞬间", MEMORY_TIME, CREATED_AT, true);

        error(shareToCircles(a, "moment", m1, c1), 404, "MOMENT_NOT_FOUND");
    }

    /**
     * 未选择圈子或重复选择同一圈子时，分享瞬间到多个圈子，失败
     */
    @Test
    void shouldRejectSharingWhenCircleSelectionIsEmptyOrRepeated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID m1 = moment(a, "共同的照片");

        error(shareToCircles(a, "moment", m1), 400, "INVALID_ARGUMENT");
        error(shareToCircles(a, "moment", m1, c1, c1), 400, "INVALID_ARGUMENT");
        browseCircleShares(a, c1).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户未登录时，将瞬间分享到圈子，失败
     */
    @Test
    void shouldRejectSharingWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID m1 = moment(a, "共同的照片");

        error(shareToCircles(null, "moment", m1, c1), 401, "UNAUTHORIZED");
    }
}

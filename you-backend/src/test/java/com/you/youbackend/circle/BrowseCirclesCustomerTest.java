package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-BROWSE 浏览圈子 */
class BrowseCirclesCustomerTest extends CircleCustomerTestSupport {
    /**
     * 用户创建或加入多个圈子时，浏览本人圈子列表，成功
     */
    @Test
    void shouldListOnlyJoinedCirclesWhenUserOpensCircleList() throws Exception {
        UUID c1 = circle(a, "旧圈子").createdAt("2026-11-20T10:00:00Z").members(a).create();
        UUID c2 = circle(b, "新圈子").createdAt("2026-11-21T10:00:00Z").members(a, b).create();
        circle(b, "他人圈子").createdAt("2026-11-22T10:00:00Z").members(b).create();
        circle(a, "已解散圈子").createdAt("2026-11-23T10:00:00Z").dissolved().members(a).create();
        circle(b, "已退出圈子").createdAt("2026-11-24T10:00:00Z").members(b).leftMembers(a).create();

        ResultActions list = browseCircles(a);
        ids(list, "id", c2, c1);
        list.andExpectAll(
                jsonPath("$.data.items[0].name").value("新圈子"),
                jsonPath("$.data.items[1].name").value("旧圈子"),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 加入时间相同的多个圈子跨页浏览时，按游标继续浏览本人圈子列表，成功
     */
    @Test
    void shouldContinueByJoinOrderWhenJoinTimesAreEqual() throws Exception {
        UUID c1 = circle(a, "较小 ID").createdAt("2026-11-21T10:00:00Z").members(a).create();
        UUID c2 = circle(a, "中间 ID").createdAt("2026-11-21T10:00:00Z").members(a).create();
        UUID c3 = circle(a, "较大 ID").createdAt("2026-11-21T10:00:00Z").members(a).create();

        ResultActions first = browseCircles(a, 2, null);
        ids(first, "id", c3, c2);
        first.andExpect(jsonPath("$.data.hasMore").value(true));

        ResultActions second = browseCircles(a, 2, data(first).path("nextCursor"));
        ids(second, "id", c1);
        second.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户没有有效圈子时，浏览本人圈子列表，成功
     */
    @Test
    void shouldReturnEmptyListWhenUserHasNoJoinedCircle() throws Exception {
        circle(b, "他人圈子").members(b).create();
        circle(a, "已解散圈子").dissolved().members(a).create();
        circle(b, "已退出圈子").members(b).leftMembers(a).create();

        browseCircles(a).andExpectAll(
                jsonPath("$.data.items").isEmpty(),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 圈子中存在成员分享、失效分享和已撤回分享时，浏览圈内分享，成功
     */
    @Test
    void shouldShowOnlyVisibleSharesWhenMemberBrowsesCircleFeed() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "有效瞬间", "2026-11-18T10:00:00Z");
        UUID m2 = moment(c, "非成员分享", "2026-11-19T10:00:00Z");
        UUID m3 = moment(b, "已删除的瞬间", "2026-11-20T10:00:00Z", CREATED_AT, true);
        UUID m4 = moment(b, "已撤回的分享", "2026-11-21T10:00:00Z");
        UUID al1 = album(b, "有效时光");
        UUID al2 = album(b, "已删除的时光", null, null, CREATED_AT, true);

        UUID s1 = circleShare(c1, b, "moment", m1, "2026-11-20T10:00:00Z", false);
        UUID s2 = circleShare(c1, b, "album", al1, "2026-11-21T10:00:00Z", false);
        circleShare(c1, c, "moment", m2, "2026-11-22T10:00:00Z", false);
        circleShare(c1, b, "moment", m4, "2026-11-23T10:00:00Z", true);
        circleShare(c1, b, "moment", m3, "2026-11-24T10:00:00Z", false);
        circleShare(c1, b, "album", al2, "2026-11-25T10:00:00Z", false);

        ResultActions feed = browseCircleShares(a, c1);
        feedShareIds(feed, s2, s1);
        feed.andExpectAll(
                jsonPath("$.data.items[*].objectId", contains(al1.toString(), m1.toString())),
                jsonPath("$.data.items[*].objectType", contains("album", "moment")),
                jsonPath("$.data.items[*].sharer.id", contains(b.toString(), b.toString())),
                jsonPath("$.data.items[0].album.id").value(al1.toString()),
                jsonPath("$.data.items[0].canWithdraw").value(false),
                jsonPath("$.data.items[1].moment.id").value(m1.toString()),
                jsonPath("$.data.items[1].canWithdraw").value(false),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 分享时间相同的多条分享跨页浏览时，按游标继续浏览圈内分享，成功
     */
    @Test
    void shouldContinueShareFeedWhenShareTimesAreEqual() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "瞬间一", "2026-11-18T10:00:00Z");
        UUID m2 = moment(b, "瞬间二", "2026-11-19T10:00:00Z");
        UUID m3 = moment(b, "瞬间三", "2026-11-20T10:00:00Z");
        UUID s1 = circleShare(c1, b, "moment", m1, "2026-11-21T10:00:00Z", false);
        UUID s2 = circleShare(c1, b, "moment", m2, "2026-11-21T10:00:00Z", false);
        UUID s3 = circleShare(c1, b, "moment", m3, "2026-11-21T10:00:00Z", false);

        ResultActions first = browseCircleShares(a, c1, 2, null);
        feedShareIds(first, s3, s2);
        first.andExpect(jsonPath("$.data.hasMore").value(true));

        ResultActions second = browseCircleShares(a, c1, 2, data(first).path("nextCursor"));
        feedShareIds(second, s1);
        second.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 非成员查看圈内分享时，浏览圈内分享，失败
     */
    @Test
    void shouldRejectBrowsingCircleSharesWhenUserIsNotMember() throws Exception {
        UUID c1 = circle(b, "旅行圈").members(b).create();

        browseCircles(c).andExpect(jsonPath("$.data.items").isEmpty());
        error(circleShares(c, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 用户未登录时，浏览本人圈子列表，失败
     */
    @Test
    void shouldRejectBrowsingCirclesWhenUserIsUnauthenticated() throws Exception {
        error(circles(null), 401, "UNAUTHORIZED");
    }
}

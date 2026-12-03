package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-LEAVE 退出圈子 */
class LeaveCircleCustomerTest extends CircleCustomerTestSupport {
    /**
     * 普通成员退出圈子时，退出圈子并撤回本人在该圈子的分享，成功
     */
    @Test
    void shouldLeaveCircleAndWithdrawOwnSharesWhenMemberChoosesToExit() throws Exception {
        UUID c1 = circle(a, "圈子一").members(a, b).create();
        UUID c2 = circle(a, "圈子二").members(a, b).create();
        UUID m1 = moment(b, "共同的照片");
        circleShare(c1, b, "moment", m1);
        UUID s2 = circleShare(c2, b, "moment", m1);

        success(leaveCircle(b, c1));

        ids(browseCircles(b), "id", c2);
        error(circleDetail(b, c1), 404, "CIRCLE_NOT_FOUND");
        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(1));
        browseCircleShares(a, c1).andExpect(jsonPath("$.data.items").isEmpty());
        ResultActions secondFeed = browseCircleShares(a, c2);
        feedShareIds(secondFeed, s2);
        feedMomentIds(secondFeed, m1);
        ids(browseYours(b), "id", m1);
    }

    /**
     * 圈子创建者选择退出圈子，失败
     */
    @Test
    void shouldRejectLeavingWhenUserIsCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(leaveCircle(a, c1), 409, "CREATOR_CANNOT_LEAVE");

        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(2));
    }

    /**
     * 圈子成员已退出后再次选择退出时，退出圈子，失败
     */
    @Test
    void shouldRejectLeavingWhenMemberHasAlreadyLeft() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        success(leaveCircle(b, c1));
        error(leaveCircle(b, c1), 404, "CIRCLE_NOT_FOUND");

        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(1));
    }

    /**
     * 非成员选择退出圈子时，退出圈子，失败
     */
    @Test
    void shouldRejectLeavingWhenUserIsNotMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(leaveCircle(c, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 圈子已被解散时，成员选择退出该圈子，失败
     */
    @Test
    void shouldRejectLeavingWhenCircleIsDissolved() throws Exception {
        UUID c1 = circle(a, "已解散圈子").dissolved().members(a, b).create();

        error(leaveCircle(b, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 用户未登录时，退出自己的圈子，失败
     */
    @Test
    void shouldRejectLeavingWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(leaveCircle(null, c1), 401, "UNAUTHORIZED");
    }
}

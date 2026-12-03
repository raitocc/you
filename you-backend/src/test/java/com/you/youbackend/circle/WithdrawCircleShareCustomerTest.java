package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-WITHDRAW-SHARE 撤回圈子分享 */
class WithdrawCircleShareCustomerTest extends CircleCustomerTestSupport {
    /**
     * 分享者撤回本人在圈内的分享时，撤回圈子分享，成功
     */
    @Test
    void shouldWithdrawOwnShareWhenSharerChoosesIt() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "一起看展");
        UUID s1 = circleShare(c1, b, "moment", m1);

        success(withdrawCircleShare(b, c1, s1));

        browseCircleShares(b, c1).andExpect(jsonPath("$.data.items").isEmpty());
        ids(browseYours(b), "id", m1);
    }

    /**
     * 圈子创建者撤回其他成员在圈内的分享时，撤回圈子分享，成功
     */
    @Test
    void shouldWithdrawAnyShareWhenCircleCreatorChoosesIt() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "一起看展");
        UUID s1 = circleShare(c1, b, "moment", m1);

        success(withdrawCircleShare(a, c1, s1));

        browseCircleShares(a, c1).andExpect(jsonPath("$.data.items").isEmpty());
        ids(browseYours(b), "id", m1);
    }

    /**
     * 普通成员撤回他人分享时，撤回圈子分享，失败
     */
    @Test
    void shouldRejectWithdrawalWhenMemberIsNotSharerOrCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(a, "他人的分享");
        UUID s1 = circleShare(c1, a, "moment", m1);

        error(withdrawCircleShare(b, c1, s1), 403, "FORBIDDEN");

        feedShareIds(browseCircleShares(b, c1), s1);
    }

    /**
     * 分享已撤回时，分享者再次撤回，成功
     */
    @Test
    void shouldKeepStateWhenSharerRetriesWithdrawal() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "一起看展");
        UUID s1 = circleShare(c1, b, "moment", m1);

        success(withdrawCircleShare(b, c1, s1));
        success(withdrawCircleShare(b, c1, s1));

        browseCircleShares(b, c1).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 同一瞬间分享到两个圈子时，分享者撤回其中一个圈子的分享，成功
     */
    @Test
    void shouldKeepShareInOtherCircleWhenOneCircleWithdraws() throws Exception {
        UUID c1 = circle(a, "圈子一").members(a, b).create();
        UUID c2 = circle(a, "圈子二").members(a, b).create();
        UUID m1 = moment(b, "共同的照片");
        UUID s1 = circleShare(c1, b, "moment", m1);
        UUID s2 = circleShare(c2, b, "moment", m1);

        success(withdrawCircleShare(b, c1, s1));

        browseCircleShares(b, c1).andExpect(jsonPath("$.data.items").isEmpty());
        ResultActions second = browseCircleShares(b, c2);
        feedShareIds(second, s2);
        feedMomentIds(second, m1);
    }

    /**
     * 非成员撤回圈内分享时，撤回圈子分享，失败
     */
    @Test
    void shouldRejectWithdrawalWhenUserIsNotMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "圈内分享");
        UUID s1 = circleShare(c1, b, "moment", m1);

        error(withdrawCircleShare(c, c1, s1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 分享记录不存在时，分享者撤回该分享，失败
     */
    @Test
    void shouldRejectWithdrawalWhenShareDoesNotExist() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(withdrawCircleShare(b, c1, newId()), 404, "SHARE_NOT_FOUND");
    }

    /**
     * 用户未登录时，撤回本人在圈内的分享，失败
     */
    @Test
    void shouldRejectWithdrawalWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();
        UUID m1 = moment(b, "圈内分享");
        UUID s1 = circleShare(c1, b, "moment", m1);

        error(withdrawCircleShare(null, c1, s1), 401, "UNAUTHORIZED");
    }
}

package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-DISSOLVE 解散圈子 */
class DissolveCircleCustomerTest extends CircleCustomerTestSupport {
    private static final String INVITE_CODE = "INVITE-C1";

    /**
     * 圈子创建者解散圈子时，解散圈子，成功
     */
    @Test
    void shouldDissolveCircleAndKeepOriginalContentWhenCreatorDissolvesIt() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();
        UUID c2 = circle(a, "日常圈").members(a, b).create();
        UUID m1 = moment(b, "共同的照片");
        circleShare(c1, b, "moment", m1);
        UUID s2 = circleShare(c2, b, "moment", m1);

        success(dissolveCircle(a, c1));

        ids(browseCircles(a), "id", c2);
        ids(browseCircles(b), "id", c2);
        error(circleDetail(a, c1), 404, "CIRCLE_NOT_FOUND");
        error(circleDetail(b, c1), 404, "CIRCLE_NOT_FOUND");
        error(circleShares(a, c1), 404, "CIRCLE_NOT_FOUND");
        ids(browseYours(b), "id", m1);
        ResultActions otherFeed = browseCircleShares(a, c2);
        feedShareIds(otherFeed, s2);
        feedMomentIds(otherFeed, m1);
        error(previewCircleJoin(b, INVITE_CODE), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 普通成员解散圈子时，解散圈子，失败
     */
    @Test
    void shouldRejectDissolvingWhenUserIsNotCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(dissolveCircle(b, c1), 403, "FORBIDDEN");

        browseCircleDetail(a, c1).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.memberCount").value(2));
    }

    /**
     * 用户未登录时，解散自己的圈子，失败
     */
    @Test
    void shouldRejectDissolvingWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();

        error(dissolveCircle(null, c1), 401, "UNAUTHORIZED");
    }
}

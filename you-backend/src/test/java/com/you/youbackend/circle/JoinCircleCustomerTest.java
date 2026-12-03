package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-JOIN 加入圈子 */
class JoinCircleCustomerTest extends CircleCustomerTestSupport {
    private static final String INVITE_CODE = "INVITE-C1";

    /**
     * 受邀人持有有效邀请码时，查看圈子加入预览，成功
     */
    @Test
    void shouldPreviewTargetWithoutJoiningWhenInviteCodeIsValid() throws Exception {
        UUID c1 = circle(a, "旅行圈")
                .description("三天的行程")
                .inviteCode(INVITE_CODE)
                .members(a)
                .create();

        success(previewCircleJoin(b, INVITE_CODE)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.circle.name").value("旅行圈"),
                jsonPath("$.data.circle.description").value("三天的行程"),
                jsonPath("$.data.circle.creator.id").value(a.toString()),
                jsonPath("$.data.isMember").value(false));
        browseCircles(b).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 受邀人通过有效邀请码确认加入时，加入圈子并查看圈内分享，成功
     */
    @Test
    void shouldJoinAndReadCircleSharesWhenInviteCodeIsValid() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a).create();
        UUID m1 = moment(a, "一起看展", MEMORY_TIME);
        UUID s1 = circleShare(c1, a, "moment", m1, "2026-11-20T10:00:00Z", false);

        success(previewCircleJoin(b, INVITE_CODE)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.isMember").value(false));
        success(joinCircle(b, INVITE_CODE));
        ids(browseCircles(b), "id", c1);

        ResultActions shares = browseCircleShares(b, c1);
        feedShareIds(shares, s1);
        feedMomentIds(shares, m1);
    }

    /**
     * 用户已是圈子成员时，通过邀请码重复加入，成功
     */
    @Test
    void shouldKeepSingleMembershipWhenExistingMemberJoinsAgain() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        success(previewCircleJoin(b, INVITE_CODE)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.isMember").value(true));
        success(joinCircle(b, INVITE_CODE));
        browseCircleDetail(b, c1).andExpectAll(
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.isCreator").value(false));
    }

    /**
     * 邀请码不存在时，查看圈子加入预览，失败
     */
    @Test
    void shouldRejectPreviewWhenInviteCodeDoesNotExist() throws Exception {
        error(previewCircleJoin(b, "INVALID-CODE"), 404, "CIRCLE_NOT_FOUND");

        browseCircles(b).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 目标圈子邀请已关闭时，通过邀请码加入圈子，失败
     */
    @Test
    void shouldRejectJoiningWhenInvitationIsClosed() throws Exception {
        circle(a, "旅行圈").inviteCode(INVITE_CODE).inviteDisabled().members(a).create();

        error(previewCircleJoin(b, INVITE_CODE), 409, "INVITATION_DISABLED");
        error(joinCircle(b, INVITE_CODE), 409, "INVITATION_DISABLED");
    }

    /**
     * 目标圈子已解散时，通过邀请码加入圈子，失败
     */
    @Test
    void shouldRejectJoiningWhenCircleHasBeenDissolved() throws Exception {
        circle(a, "旅行圈").dissolved().inviteCode(INVITE_CODE).members(a).create();

        error(previewCircleJoin(b, INVITE_CODE), 404, "CIRCLE_NOT_FOUND");
        error(joinCircle(b, INVITE_CODE), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 用户被管理者移除并限制加入时，通过邀请码重新加入圈子，失败
     */
    @Test
    void shouldRejectJoiningWhenUserIsRestricted() throws Exception {
        circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a).restrictedMembers(b).create();

        error(previewCircleJoin(b, INVITE_CODE), 403, "JOIN_RESTRICTED");
        error(joinCircle(b, INVITE_CODE), 403, "JOIN_RESTRICTED");
        browseCircles(b).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户主动退出圈子后再次通过邀请码加入时，恢复成员关系，成功
     */
    @Test
    void shouldRestoreMembershipWhenLeftUserJoinsAgain() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a).leftMembers(b).create();

        success(previewCircleJoin(b, INVITE_CODE)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.isMember").value(false));
        success(joinCircle(b, INVITE_CODE));
        browseCircleDetail(b, c1).andExpectAll(
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.isCreator").value(false));
    }

    /**
     * 用户未登录时，通过邀请码加入圈子，失败
     */
    @Test
    void shouldRejectJoiningWhenUserIsUnauthenticated() throws Exception {
        circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a).create();

        error(joinCircle(null, INVITE_CODE), 401, "UNAUTHORIZED");
    }
}

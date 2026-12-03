package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-INVITATION 邀请成员 */
class CircleInvitationCustomerTest extends CircleCustomerTestSupport {
    private static final String INVITE_CODE = "INVITE-C1";

    /**
     * 圈子成员打开邀请入口时，查看当前邀请码，成功
     */
    @Test
    void shouldReturnInviteCodeWhenMemberOpensInvitation() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        browseCircleInvitation(b, c1).andExpectAll(
                jsonPath("$.data.inviteEnabled").value(true),
                jsonPath("$.data.inviteCode").value(INVITE_CODE));
    }

    /**
     * 圈子邀请已关闭时，成员查看邀请码，成功
     */
    @Test
    void shouldReturnNullCodeWhenInvitationIsClosed() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).inviteDisabled().members(a, b).create();

        browseCircleInvitation(b, c1).andExpectAll(
                jsonPath("$.data.inviteEnabled").value(false),
                jsonPath("$.data.inviteCode").value(nullValue()));
    }

    /**
     * 圈子创建者关闭邀请时，成员使用邀请码进入圈子，失败
     */
    @Test
    void shouldCloseInvitationWhenCreatorUpdatesIt() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        success(updateCircleInvitation(a, c1, false)).andExpectAll(
                jsonPath("$.data.inviteEnabled").value(false),
                jsonPath("$.data.inviteCode").value(nullValue()));

        browseCircleInvitation(b, c1).andExpectAll(
                jsonPath("$.data.inviteEnabled").value(false),
                jsonPath("$.data.inviteCode").value(nullValue()));
        error(previewCircleJoin(b, INVITE_CODE), 409, "INVITATION_DISABLED");
        error(joinCircle(b, INVITE_CODE), 409, "INVITATION_DISABLED");
    }

    /**
     * 圈子创建者重新开启邀请时，保留原邀请码，成功
     */
    @Test
    void shouldReopenInvitationAndKeepCodeWhenCreatorUpdatesIt() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).inviteDisabled().members(a).create();

        success(updateCircleInvitation(a, c1, true)).andExpectAll(
                jsonPath("$.data.inviteEnabled").value(true),
                jsonPath("$.data.inviteCode").value(INVITE_CODE));

        success(previewCircleJoin(b, INVITE_CODE)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.isMember").value(false));
    }

    /**
     * 圈子创建者重置邀请码时，旧邀请码立即失效、新邀请码立即生效
     */
    @Test
    void shouldInvalidateOldCodeWhenCreatorResetsInvitation() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a).create();
        ResultActions before = browseCircleInvitation(a, c1);
        before.andExpect(jsonPath("$.data.inviteCode").value(INVITE_CODE));
        String oldCode = data(before).path("inviteCode").asString();

        ResultActions reset = success(resetCircleInvitation(a, c1));
        reset.andExpectAll(
                jsonPath("$.data.inviteEnabled").value(true),
                jsonPath("$.data.inviteCode").isString());
        String newCode = data(reset).path("inviteCode").asString();

        error(previewCircleJoin(b, oldCode), 404, "CIRCLE_NOT_FOUND");
        success(previewCircleJoin(b, newCode)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.isMember").value(false));
    }

    /**
     * 非成员查看圈子邀请码时，查看当前邀请码，失败
     */
    @Test
    void shouldRejectInvitationViewWhenUserIsNotMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        error(circleInvitation(c, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 普通成员关闭圈子邀请，失败
     */
    @Test
    void shouldRejectInvitationUpdateWhenUserIsNotCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        error(updateCircleInvitation(b, c1, false), 403, "FORBIDDEN");

        browseCircleInvitation(a, c1).andExpectAll(
                jsonPath("$.data.inviteEnabled").value(true),
                jsonPath("$.data.inviteCode").value(INVITE_CODE));
    }

    /**
     * 普通成员重置圈子邀请码，失败
     */
    @Test
    void shouldRejectInvitationResetWhenUserIsNotCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        error(resetCircleInvitation(b, c1), 403, "FORBIDDEN");

        browseCircleInvitation(a, c1).andExpect(jsonPath("$.data.inviteCode").value(INVITE_CODE));
    }

    /**
     * 用户未登录时，查看圈子邀请码，失败
     */
    @Test
    void shouldRejectInvitationViewWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();

        error(circleInvitation(null, c1), 401, "UNAUTHORIZED");
    }
}

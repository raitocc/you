package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-MANAGE-MEMBERS 成员管理 */
class ManageCircleMembersCustomerTest extends CircleCustomerTestSupport {
    private static final String INVITE_CODE = "INVITE-C1";

    /**
     * 普通成员查看圈子成员时，查看成员列表，成功
     */
    @Test
    void shouldAllowMemberToViewMembersWhenCircleIsAccessible() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        browseCircleDetail(b, c1).andExpectAll(
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.members", hasSize(2)),
                jsonPath("$.data.members[*].user.id", contains(a.toString(), b.toString())),
                jsonPath("$.data.members[0].isCreator").value(true),
                jsonPath("$.data.members[1].isCreator").value(false));
        error(circleJoinRestrictions(b, c1), 403, "FORBIDDEN");
    }

    /**
     * 圈子创建者移除普通成员，成功
     */
    @Test
    void shouldRemoveMemberAndWithdrawSharesWhenCreatorRemovesMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a, b).create();
        UUID m1 = moment(b, "一起看展");
        circleShare(c1, b, "moment", m1);

        success(removeCircleMember(a, c1, b));

        error(circleDetail(b, c1), 404, "CIRCLE_NOT_FOUND");
        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(1));
        browseCircleShares(a, c1).andExpect(jsonPath("$.data.items").isEmpty());
        restrictionUserIds(browseCircleJoinRestrictions(a, c1), b);
        error(previewCircleJoin(b, INVITE_CODE), 403, "JOIN_RESTRICTED");
        ids(browseYours(b), "id", m1);
    }

    /**
     * 圈子创建者尝试移除自己，失败
     */
    @Test
    void shouldRejectRemovingCreatorWhenTargetIsSelf() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(removeCircleMember(a, c1, a), 403, "FORBIDDEN");

        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(2));
    }

    /**
     * 普通成员移除其他成员，失败
     */
    @Test
    void shouldRejectRemovingMemberWhenUserIsNotCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b, c).create();

        error(removeCircleMember(b, c1, c), 403, "FORBIDDEN");

        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(3));
    }

    /**
     * 目标用户不是圈子成员时，移除圈子成员，失败
     */
    @Test
    void shouldRejectRemovingUserWhenTargetIsNotMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();

        error(removeCircleMember(a, c1, b), 409, "TARGET_UNAVAILABLE");
    }

    /**
     * 目标用户已被移除并仍受加入限制时，创建者再次移除该成员，成功
     */
    @Test
    void shouldKeepRestrictionWhenCreatorRemovesRestrictedMemberAgain() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).restrictedMembers(b).create();

        success(removeCircleMember(a, c1, b));

        restrictionUserIds(browseCircleJoinRestrictions(a, c1), b);
    }

    /**
     * 圈子存在被移除并限制加入的用户时，创建者查看加入限制，成功
     */
    @Test
    void shouldListRestrictedUsersWhenCreatorOpensRestrictionList() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).restrictedMembers(b).create();

        restrictionUserIds(browseCircleJoinRestrictions(a, c1), b);
    }

    /**
     * 创建者解除用户的加入限制时，该用户重新加入圈子，成功
     */
    @Test
    void shouldAllowUserToJoinWhenCreatorClearsRestriction() throws Exception {
        UUID c1 = circle(a, "旅行圈").inviteCode(INVITE_CODE).members(a).restrictedMembers(b).create();

        success(clearCircleJoinRestriction(a, c1, b));
        browseCircleJoinRestrictions(a, c1).andExpect(jsonPath("$.data").isEmpty());
        success(previewCircleJoin(b, INVITE_CODE)).andExpectAll(
                jsonPath("$.data.circle.id").value(c1.toString()),
                jsonPath("$.data.isMember").value(false));
        success(joinCircle(b, INVITE_CODE));
        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.memberCount").value(2));
    }

    /**
     * 用户未登录时，移除圈子成员，失败
     */
    @Test
    void shouldRejectRemovingMemberWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(removeCircleMember(null, c1, b), 401, "UNAUTHORIZED");
    }
}

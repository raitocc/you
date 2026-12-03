package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-LEAVE 退出同行 */
class LeaveGatheringCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 普通成员选择退出同行时，退出同行，成功
     */
    @Test
    void shouldLeaveGatheringWhenMemberChoosesToExit() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        success(leaveGathering(b, gathering));

        ids(browseGatherings(b), "id");
        error(gatheringDetail(b, gathering), 403, "FORBIDDEN");
        error(gatheringMembers(b, gathering), 403, "FORBIDDEN");
        browseGatheringDetail(a, gathering).andExpect(jsonPath("$.data.memberCount").value(1));
        ids(browseGatheringMembers(a, gathering), "id", a);
    }

    /**
     * 同行成员退出时，本人瞬间自动取消该同行关联，成功
     */
    @Test
    void shouldUnlinkOnlyOwnMomentsWhenMemberLeaves() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID third = moment(a, "第三天", "2026-11-20T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(first, second, third).create();

        success(leaveGathering(b, gathering));

        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.momentCount").value(2));
        ids(browseGatheringMoments(a, gathering), "id", first, third);
        ids(browseYours(b), "id", second);
    }

    /**
     * 同行创建者选择退出同行时，退出同行，失败
     */
    @Test
    void shouldRejectLeavingWhenUserIsCreator() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        error(leaveGathering(a, gathering), 400, "GATHERING_CREATOR_CANNOT_LEAVE");

        browseGatheringDetail(a, gathering).andExpect(jsonPath("$.data.memberCount").value(2));
        ids(browseGatheringMembers(a, gathering), "id", a, b);
    }

    /**
     * 同行已结束时，普通成员退出该同行，成功
     */
    @Test
    void shouldAllowMemberToLeaveWhenGatheringHasEnded() throws Exception {
        UUID gathering = gathering(a, "旧旅行").ended().members(a, b).create();

        success(leaveGathering(b, gathering));

        ids(browseGatherings(b), "id");
        browseGatheringDetail(a, gathering).andExpect(jsonPath("$.data.memberCount").value(1));
    }

    /**
     * 同行成员已退出后再次选择退出时，退出同行，失败
     */
    @Test
    void shouldRejectLeavingWhenMemberHasAlreadyLeft() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        success(leaveGathering(b, gathering));
        error(leaveGathering(b, gathering), 403, "FORBIDDEN");

        ids(browseGatheringMembers(a, gathering), "id", a);
    }

    /**
     * 非成员选择退出同行时，退出同行，失败
     */
    @Test
    void shouldRejectLeavingWhenUserIsNotMember() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        error(leaveGathering(c, gathering), 403, "FORBIDDEN");
    }

    /**
     * 同行已被解散时，成员选择退出该同行，失败
     */
    @Test
    void shouldRejectLeavingWhenGatheringIsDissolved() throws Exception {
        UUID gathering = gathering(a, "已解散同行").dissolved().members(a, b).create();

        error(leaveGathering(b, gathering), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 用户未登录时，退出自己的同行，失败
     */
    @Test
    void shouldRejectLeavingWhenUserIsUnauthenticated() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        error(leaveGathering(null, gathering), 401, "UNAUTHORIZED");
    }
}

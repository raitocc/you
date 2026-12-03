package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-END 结束同行 */
class EndGatheringCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 同行管理者结束进行中的同行时，结束同行，成功
     */
    @Test
    void shouldEndGatheringAndKeepMembersAndMomentsWhenCreatorEndsIt() throws Exception {
        UUID firstMoment = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID secondMoment = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(firstMoment, secondMoment).create();

        success(endGathering(a, gathering));

        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.status").value("ENDED"),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(2));

        ResultActions list = browseGatherings(a);
        ids(list, "id", gathering);
        list.andExpectAll(
                jsonPath("$.data.items[0].status").value("ENDED"),
                jsonPath("$.data.items[0].memberCount").value(2),
                jsonPath("$.data.items[0].momentCount").value(2));

        browseGatheringDetail(b, gathering).andExpect(jsonPath("$.data.status").value("ENDED"));

        ids(browseGatheringMoments(b, gathering), "id", firstMoment, secondMoment);
    }

    /**
     * 同行已被管理者结束时，受邀人通过原邀请码加入，失败
     */
    @Test
    void shouldCloseInvitationWhenCreatorEndsGathering() throws Exception {
        UUID gathering = gathering(a, "旅行记录").inviteCode("INVITE-G1").members(a).create();

        success(endGathering(a, gathering));

        error(previewGatheringJoin(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
        error(joinGathering(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
    }

    /**
     * 同行已结束时，管理者再次结束同行，成功
     */
    @Test
    void shouldKeepEndedStateWhenCreatorEndsAgain() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();

        success(endGathering(a, gathering));
        success(endGathering(a, gathering));

        browseGatheringDetail(a, gathering).andExpect(jsonPath("$.data.status").value("ENDED"));
    }

    /**
     * 普通成员结束同行时，结束同行，失败
     */
    @Test
    void shouldRejectEndingWhenUserIsNotManager() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        error(endGathering(b, gathering), 403, "FORBIDDEN");

        browseGatheringDetail(a, gathering).andExpect(jsonPath("$.data.status").value("ONGOING"));
    }

    /**
     * 同行已被解散时，管理者结束该同行，失败
     */
    @Test
    void shouldRejectEndingWhenGatheringIsDissolved() throws Exception {
        UUID gathering = gathering(a, "已解散同行").dissolved().members(a).create();

        error(endGathering(a, gathering), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 用户未登录时，结束自己的同行，失败
     */
    @Test
    void shouldRejectEndingWhenUserIsUnauthenticated() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();

        error(endGathering(null, gathering), 401, "UNAUTHORIZED");
    }
}

package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-JOIN 加入同行 */
class JoinGatheringCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 受邀人持有有效邀请码时，查看同行加入预览，成功
     */
    @Test
    void shouldPreviewTargetWithoutJoiningWhenInviteCodeIsValid() throws Exception {
        UUID gathering = gathering(a, "旅行记录")
                .description("三天的行程")
                .inviteCode("INVITE-G1")
                .members(a)
                .create();

        success(previewGatheringJoin(b, "INVITE-G1")).andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的行程"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.isMember").value(false));
        ids(browseGatherings(b), "id");
    }

    /**
     * 受邀人通过有效邀请码确认加入时，加入同行并查看历史瞬间，成功
     */
    @Test
    void shouldJoinAndReadHistoricalMomentsWhenInviteCodeIsValid() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录")
                .inviteCode("INVITE-G1")
                .members(a)
                .moments(first, second)
                .create();

        success(previewGatheringJoin(b, "INVITE-G1")).andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.isMember").value(false));
        success(joinGathering(b, "INVITE-G1")).andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(2));
        ids(browseGatherings(b), "id", gathering);
        ResultActions moments = browseGatheringMoments(b, gathering);
        ids(moments, "id", first, second);
        moments.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户已是同行成员时，通过邀请码重复加入，成功
     */
    @Test
    void shouldKeepSingleMembershipWhenExistingMemberJoinsAgain() throws Exception {
        UUID gathering = gathering(a, "旅行记录")
                .inviteCode("INVITE-G1")
                .members(a, b)
                .create();

        success(previewGatheringJoin(b, "INVITE-G1")).andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.isMember").value(true));
        success(joinGathering(b, "INVITE-G1")).andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.memberCount").value(2));
        ids(browseGatheringMembers(b, gathering), "id", a, b);
    }

    /**
     * 邀请码不存在时，查看同行加入预览，失败
     */
    @Test
    void shouldRejectPreviewWhenInviteCodeDoesNotExist() throws Exception {
        error(previewGatheringJoin(b, "INVALID-CODE"), 404, "GATHERING_INVITATION_UNAVAILABLE");
        ids(browseGatherings(b), "id");
    }

    /**
     * 目标同行已结束时，通过邀请码加入同行，失败
     */
    @Test
    void shouldRejectJoiningWhenGatheringHasEnded() throws Exception {
        gathering(a, "旅行记录")
                .ended()
                .inviteCode("INVITE-G1")
                .members(a)
                .create();

        error(previewGatheringJoin(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
        error(joinGathering(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
        ids(browseGatherings(b), "id");
    }

    /**
     * 目标同行已解散时，通过邀请码加入同行，失败
     */
    @Test
    void shouldRejectJoiningWhenGatheringHasBeenDissolved() throws Exception {
        gathering(a, "旅行记录")
                .dissolved()
                .inviteCode("INVITE-G1")
                .members(a)
                .create();

        error(previewGatheringJoin(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
        error(joinGathering(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
    }

    /**
     * 用户未登录时，通过邀请码加入同行，失败
     */
    @Test
    void shouldRejectJoiningWhenUserIsUnauthenticated() throws Exception {
        gathering(a, "旅行记录")
                .inviteCode("INVITE-G1")
                .members(a)
                .create();

        error(joinGathering(null, "INVITE-G1"), 401, "UNAUTHORIZED");
    }
}

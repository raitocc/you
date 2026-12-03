package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-DISSOLVE 解散同行 */
class DissolveGatheringCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 同行管理者解散进行中的同行时，解散同行，成功
     */
    @Test
    void shouldDissolveGatheringAndKeepMomentsWhenCreatorDissolvesIt() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID target = gathering(a, "旅行记录").members(a, b).moments(first, second).create();

        success(dissolveGathering(a, target));
        ids(browseGatherings(a), "id");
        ids(browseGatherings(b), "id");
        error(gatheringDetail(a, target), 404, "GATHERING_NOT_FOUND");
        error(gatheringMembers(a, target), 404, "GATHERING_NOT_FOUND");
        error(gatheringMoments(a, target), 404, "GATHERING_NOT_FOUND");
        ids(browseYours(a), "id", first);
        ids(browseYours(b), "id", second);
    }

    /**
     * 同行解散后原瞬间仍有效时，作者将瞬间关联到新同行，成功
     */
    @Test
    void shouldAllowMomentToBeLinkedAgainWhenGatheringIsDissolved() throws Exception {
        UUID photo = moment(a, "旅行照片", "2026-11-18T10:00:00Z");
        UUID target = gathering(a, "旅行记录").members(a).moments(photo).create();

        success(dissolveGathering(a, target));
        ResultActions newGathering = success(createGathering(a, "新的旅行", null));
        newGathering.andExpect(jsonPath("$.data.name").value("新的旅行"));
        UUID created = gatheringId(newGathering);
        success(addGatheringMoments(a, created, photo));
        ids(browseGatheringMoments(a, created), "id", photo);
    }

    /**
     * 同行已结束时，管理者解散该同行，成功
     */
    @Test
    void shouldDissolveEndedGatheringWhenCreatorChoosesIt() throws Exception {
        UUID target = gathering(a, "旧旅行").ended().members(a, b).create();

        success(dissolveGathering(a, target));
        error(gatheringDetail(a, target), 404, "GATHERING_NOT_FOUND");
        error(gatheringDetail(b, target), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 普通成员解散同行时，解散同行，失败
     */
    @Test
    void shouldRejectDissolvingWhenUserIsNotManager() throws Exception {
        UUID target = gathering(a, "旅行记录").members(a, b).create();

        error(dissolveGathering(b, target), 403, "FORBIDDEN");
        browseGatheringDetail(a, target).andExpect(jsonPath("$.data.name").value("旅行记录"));
    }

    /**
     * 同行已被管理者解散时，受邀人通过原邀请码加入该同行，失败
     */
    @Test
    void shouldInvalidateInvitationWhenCreatorDissolvesGathering() throws Exception {
        UUID target = gathering(a, "旅行记录").inviteCode("INVITE-G1").members(a).create();

        success(dissolveGathering(a, target));
        error(previewGatheringJoin(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
        error(joinGathering(b, "INVITE-G1"), 404, "GATHERING_INVITATION_UNAVAILABLE");
    }

    /**
     * 用户未登录时，解散自己的同行，失败
     */
    @Test
    void shouldRejectDissolvingWhenUserIsUnauthenticated() throws Exception {
        UUID target = gathering(a, "旅行记录").members(a).create();

        error(dissolveGathering(null, target), 401, "UNAUTHORIZED");
    }
}

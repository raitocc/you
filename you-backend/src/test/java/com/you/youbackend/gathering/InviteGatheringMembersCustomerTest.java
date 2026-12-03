package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-INVITE 邀请加入同行 */
class InviteGatheringMembersCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 同行成员打开邀请入口时，查看长期邀请码，成功
     */
    @Test
    void shouldExposeInviteCodeWhenMemberOpensInvitation() throws Exception {
        UUID g1 = gathering(a, "旅行记录").description("三天的行程").inviteCode("INVITE-G1").members(a, b).create();

        ResultActions detail = browseGatheringDetail(b, g1);
        detail.andExpectAll(
                jsonPath("$.data.id").value(g1.toString()),
                jsonPath("$.data.inviteCode").value("INVITE-G1"));

        ResultActions preview = success(previewGatheringJoin(b, "INVITE-G1"));
        preview.andExpectAll(
                jsonPath("$.data.id").value(g1.toString()),
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.isMember").value(true));
    }

    /**
     * 同行创建者在创建后十分钟内开启面对面邀请时，开启面对面邀请，成功
     */
    @Test
    void shouldOpenFaceToFaceWhenCreatorStartsIt() throws Exception {
        ResultActions created = success(createGathering(a, "旅行记录", null));
        created.andExpect(jsonPath("$.data.name").value("旅行记录"));
        UUID gathering = gatheringId(created);

        ResultActions opened = success(openFaceToFace(a, gathering, "4821", 31.2304, 121.4737));
        opened.andExpectAll(
                jsonPath("$.data.gatheringId").value(gathering.toString()),
                jsonPath("$.data.faceCode").value("4821"),
                jsonPath("$.data.expiresAt").isString());
    }

    /**
     * 同行已开启面对面邀请时，创建者再次开启，失败
     */
    @Test
    void shouldRejectFaceToFaceOpeningWhenInvitationIsAlreadyOpen() throws Exception {
        UUID g1 = gathering(a, "旅行记录").faceCode("4821").members(a).create();

        error(openFaceToFace(a, g1, "1357", 31.2304, 121.4737), 409, "FACE_TO_FACE_ALREADY_OPENED");
    }

    /**
     * 同行普通成员开启面对面邀请时，开启面对面邀请，失败
     */
    @Test
    void shouldRejectFaceToFaceOpeningWhenUserIsNotCreator() throws Exception {
        UUID g1 = gathering(a, "旅行记录").inviteCode("INVITE-G1").members(a, b).create();

        error(openFaceToFace(b, g1, "4821", 31.2304, 121.4737), 403, "FORBIDDEN");
    }

    /**
     * 同行创建已超过十分钟时，创建者开启面对面邀请，失败
     */
    @Test
    void shouldRejectFaceToFaceOpeningWhenCreationWindowHasEnded() throws Exception {
        UUID g1 = gathering(a, "旅行记录").createdAt("2020-01-01T00:00:00Z").members(a).create();

        error(openFaceToFace(a, g1, "4821", 31.2304, 121.4737), 400, "FACE_TO_FACE_WINDOW_EXPIRED");
    }

    /**
     * 同行邀请已关闭时，创建者开启面对面邀请，失败
     */
    @Test
    void shouldRejectFaceToFaceOpeningWhenInvitationIsClosed() throws Exception {
        UUID g1 = gathering(a, "旅行记录").ended().members(a).create();

        error(openFaceToFace(a, g1, "4821", 31.2304, 121.4737), 400, "GATHERING_INVITATION_DISABLED");
    }

    /**
     * 受邀人位于发起位置一百米内且短码匹配时，查找附近同行，成功
     */
    @Test
    void shouldListNearbyCandidatesByDistanceWhenFaceCodeMatches() throws Exception {
        ResultActions createdFirst = success(createGathering(a, "同行一", null));
        createdFirst.andExpect(jsonPath("$.data.name").value("同行一"));
        UUID first = gatheringId(createdFirst);

        ResultActions createdSecond = success(createGathering(b, "同行二", null));
        createdSecond.andExpect(jsonPath("$.data.name").value("同行二"));
        UUID second = gatheringId(createdSecond);

        success(openFaceToFace(a, first, "4821", 31.2304, 121.4737));
        success(openFaceToFace(b, second, "4821", 31.2305, 121.4738));

        ResultActions candidates = success(previewFaceToFace(c, "4821", 31.2304, 121.4737));
        candidateIds(candidates, first, second);
        candidates.andExpectAll(
                jsonPath("$.data[0].gathering.id").value(first.toString()),
                jsonPath("$.data[0].gathering.name").value("同行一"),
                jsonPath("$.data[0].isMember").value(false),
                jsonPath("$.data[0].distanceMeters").value(lessThanOrEqualTo(100.0)),
                jsonPath("$.data[0].expiresAt").isString(),
                jsonPath("$.data[1].gathering.id").value(second.toString()),
                jsonPath("$.data[1].gathering.name").value("同行二"),
                jsonPath("$.data[1].isMember").value(false),
                jsonPath("$.data[1].distanceMeters").value(lessThanOrEqualTo(100.0)),
                jsonPath("$.data[1].expiresAt").isString());
    }

    /**
     * 受邀人已通过面对面短码加入候选同行时，查看附近同行候选，成功
     */
    @Test
    void shouldMarkJoinedCandidateWhenMemberPreviewsNearbyGatherings() throws Exception {
        ResultActions created = success(createGathering(a, "旅行记录", null));
        UUID gathering = gatheringId(created);
        success(openFaceToFace(a, gathering, "4821", 31.2304, 121.4737));

        ResultActions before = success(previewFaceToFace(c, "4821", 31.2304, 121.4737));
        candidateIds(before, gathering);
        before.andExpectAll(
                jsonPath("$.data[0].gathering.name").value("旅行记录"),
                jsonPath("$.data[0].isMember").value(false),
                jsonPath("$.data[0].expiresAt").isString());

        ResultActions joined = success(joinFaceToFace(c, gathering, "4821"));
        joined.andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.memberCount").value(2));

        ResultActions after = success(previewFaceToFace(c, "4821", 31.2304, 121.4737));
        candidateIds(after, gathering);
        after.andExpectAll(
                jsonPath("$.data[0].gathering.name").value("旅行记录"),
                jsonPath("$.data[0].isMember").value(true),
                jsonPath("$.data[0].expiresAt").isString());
    }

    /**
     * 附近没有同码同行时，查找附近同行，成功
     */
    @Test
    void shouldReturnEmptyCandidatesWhenNoNearbyGatheringMatches() throws Exception {
        ResultActions created = success(createGathering(a, "旅行记录", null));
        UUID gathering = gatheringId(created);
        success(openFaceToFace(a, gathering, "4821", 31.2304, 121.4737));

        success(previewFaceToFace(c, "9999", 31.2304, 121.4737))
                .andExpect(jsonPath("$.data").isEmpty());
        success(previewFaceToFace(c, "4821", 31.2404, 121.4737))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    /**
     * 受邀人提交的短码不匹配时，通过面对面短码加入同行，失败
     */
    @Test
    void shouldRejectFaceToFaceJoiningWhenFaceCodeDoesNotMatch() throws Exception {
        ResultActions created = success(createGathering(a, "旅行记录", null));
        UUID gathering = gatheringId(created);
        success(openFaceToFace(a, gathering, "4821", 31.2304, 121.4737));

        error(joinFaceToFace(c, gathering, "0000"), 404, "FACE_TO_FACE_INVITATION_UNAVAILABLE");
        browseGatheringDetail(a, gathering).andExpect(jsonPath("$.data.memberCount").value(1));
    }

    /**
     * 面对面邀请已过期时，受邀人确认加入同行，失败
     */
    @Test
    void shouldRejectFaceToFaceJoiningWhenInvitationHasExpired() throws Exception {
        UUID g1 = gathering(a, "旅行记录").inviteCode("INVITE-G1").faceCode("4821")
                .createdAt("2020-01-01T00:00:00Z").members(a).create();

        error(joinFaceToFace(c, g1, "4821"), 404, "FACE_TO_FACE_INVITATION_UNAVAILABLE");
        browseGatheringDetail(a, g1).andExpect(jsonPath("$.data.memberCount").value(1));
    }

    /**
     * 用户未登录时，查找附近同行，失败
     */
    @Test
    void shouldRejectFaceToFacePreviewWhenUserIsUnauthenticated() throws Exception {
        error(previewFaceToFace(null, "4821", 31.2304, 121.4737), 401, "UNAUTHORIZED");
    }
}

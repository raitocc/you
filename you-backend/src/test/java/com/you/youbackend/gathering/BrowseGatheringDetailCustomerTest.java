package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-BROWSE-DETAIL 查看同行详情 */
class BrowseGatheringDetailCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 同行成员打开包含多个瞬间的同行时，查看同行信息、成员和瞬间，成功
     */
    @Test
    void shouldShowGatheringInfoMembersAndOrderedMomentsWhenMemberOpensIt() throws Exception {
        UUID thirdDay = moment(b, "第三天", "2026-11-20T10:00:00Z");
        UUID firstDay = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID secondDay = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录")
                .description("三天的行程")
                .inviteCode("INVITE-G1")
                .members(a, b)
                .moments(thirdDay, firstDay, secondDay)
                .create();

        browseGatheringDetail(b, gathering).andExpectAll(
                jsonPath("$.data.id").value(gathering.toString()),
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的行程"),
                jsonPath("$.data.status").value("ONGOING"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(3),
                jsonPath("$.data.inviteCode").value("INVITE-G1"));

        ResultActions members = browseGatheringMembers(b, gathering);
        ids(members, "id", a, b);
        members.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());

        ResultActions moments = browseGatheringMoments(b, gathering);
        ids(moments, "id", firstDay, secondDay, thirdDay);
        moments.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 同行尚未关联任何瞬间时，成员查看同行详情，成功
     */
    @Test
    void shouldReturnEmptyMomentsWhenGatheringHasNoMoment() throws Exception {
        UUID gathering = gathering(a, "空同行").members(a, b).create();

        browseGatheringDetail(b, gathering).andExpectAll(
                jsonPath("$.data.name").value("空同行"),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(0));

        browseGatheringMoments(b, gathering).andExpectAll(
                jsonPath("$.data.items").isEmpty(),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 同行已结束时，成员查看同行详情和瞬间，成功
     */
    @Test
    void shouldKeepGatheringReadableWhenStatusIsEnded() throws Exception {
        UUID lastDay = moment(a, "最后一天", "2026-11-20T10:00:00Z");
        UUID gathering = gathering(a, "旧旅行").ended().members(a, b).moments(lastDay).create();

        browseGatheringDetail(b, gathering).andExpectAll(
                jsonPath("$.data.name").value("旧旅行"),
                jsonPath("$.data.status").value("ENDED"),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(1));

        ids(browseGatheringMoments(b, gathering), "id", lastDay);
    }

    /**
     * 非成员按同行标识打开他人同行时，查看同行详情，失败
     */
    @Test
    void shouldDenyGatheringAccessWhenReaderIsNotMember() throws Exception {
        UUID firstDay = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(firstDay).create();

        error(gatheringDetail(c, gathering), 403, "FORBIDDEN");
        error(gatheringMembers(c, gathering), 403, "FORBIDDEN");
        error(gatheringMoments(c, gathering), 403, "FORBIDDEN");
    }

    /**
     * 同行已被创建者解散时，成员查看该同行详情，失败
     */
    @Test
    void shouldDenyGatheringAccessWhenGatheringIsDissolved() throws Exception {
        UUID gathering = gathering(a, "已解散同行").dissolved().members(a, b).create();

        error(gatheringDetail(b, gathering), 404, "GATHERING_NOT_FOUND");
        error(gatheringMoments(b, gathering), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 同行中包含已删除瞬间时，成员查看同行详情，成功
     */
    @Test
    void shouldExcludeDeletedMomentAndKeepCountConsistentWhenMemberOpensGathering() throws Exception {
        UUID kept = moment(a, "仍然有效", "2026-11-18T10:00:00Z");
        UUID deleted = moment(b, "已删除的记录", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(kept, deleted).create();

        deleteMoment(b, deleted);

        browseGatheringDetail(b, gathering).andExpect(
                jsonPath("$.data.momentCount").value(1));
        ids(browseGatheringMoments(b, gathering), "id", kept);
        browseGatherings(b).andExpectAll(
                jsonPath("$.data.items[0].id").value(gathering.toString()),
                jsonPath("$.data.items[0].momentCount").value(1));
    }

    /**
     * 多个瞬间记忆时间相同时，按游标继续浏览同行瞬间，成功
     */
    @Test
    void shouldContinueMomentsWithoutDuplicatesWhenMemoryTimesAreEqual() throws Exception {
        UUID first = moment(a, "较小 ID", "2026-11-20T10:00:00Z", "2026-11-21T10:00:00Z");
        UUID second = moment(a, "中间 ID", "2026-11-20T10:00:00Z", "2026-11-21T10:00:00Z");
        UUID third = moment(a, "较大 ID", "2026-11-20T10:00:00Z", "2026-11-21T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a).moments(first, second, third).create();

        ResultActions firstPage = browseGatheringMoments(a, gathering, 2, null);
        ids(firstPage, "id", first, second);
        firstPage.andExpectAll(
                jsonPath("$.data.hasMore").value(true),
                jsonPath("$.data.nextCursor").isMap());

        JsonNode cursor = data(firstPage).path("nextCursor");
        ResultActions secondPage = browseGatheringMoments(a, gathering, 2, cursor);
        ids(secondPage, "id", third);
        secondPage.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 同行成员从同行瞬间列表打开仍关联的瞬间时，查看瞬间详情，成功
     */
    @Test
    void shouldShowMomentDetailWhenMemberOpensMomentFromGathering() throws Exception {
        UUID shared = moment(a, "一起看展", "2026-11-18T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(shared).create();

        browseGatheringMomentDetail(b, gathering, shared).andExpectAll(
                jsonPath("$.data.id").value(shared.toString()),
                jsonPath("$.data.author.id").value(a.toString()),
                jsonPath("$.data.body").value("一起看展"));
    }

    /**
     * 用户未登录时，查看同行详情，失败
     */
    @Test
    void shouldRejectBrowsingGatheringDetailWhenUserIsUnauthenticated() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();

        error(gatheringDetail(null, gathering), 401, "UNAUTHORIZED");
    }
}

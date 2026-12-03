package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-LINK-MOMENTS 关联瞬间到同行 */
class LinkGatheringMomentsCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 同行成员选择本人有效瞬间加入同行时，关联瞬间到同行，成功
     */
    @Test
    void shouldLinkOwnMomentsWhenMemberAddsThemToGathering() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");

        success(addGatheringMoments(a, gathering, first, second));

        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(2));
        ResultActions moments = browseGatheringMoments(a, gathering);
        ids(moments, "id", first, second);
        moments.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
        browseGatherings(a).andExpectAll(
                jsonPath("$.data.items[0].id").value(gathering.toString()),
                jsonPath("$.data.items[0].momentCount").value(2));
    }

    /**
     * 加入已关联当前同行和重复提交的瞬间时，关联瞬间到同行，成功
     */
    @Test
    void shouldKeepSingleReferenceWhenAddingExistingAndRepeatedMoments() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a).moments(first).create();
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");

        success(addGatheringMoments(a, gathering, second, second, first));

        browseGatheringDetail(a, gathering).andExpect(
                jsonPath("$.data.momentCount").value(2));
        ids(browseGatheringMoments(a, gathering), "id", first, second);
    }

    /**
     * 批量关联的瞬间中包含非本人发布的瞬间时，关联瞬间到同行，失败
     */
    @Test
    void shouldRejectWholeAdditionWhenAnyMomentIsNotOwned() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a, b).create();
        UUID own = moment(a, "本人的记录", "2026-11-18T10:00:00Z");
        UUID other = moment(b, "他人的记录", "2026-11-19T10:00:00Z");

        error(addGatheringMoments(a, gathering, own, other), 400, "INVALID_ARGUMENT");

        browseGatheringDetail(a, gathering).andExpect(
                jsonPath("$.data.momentCount").value(0));
        browseGatheringMoments(a, gathering).andExpect(
                jsonPath("$.data.items").isEmpty());
    }

    /**
     * 批量关联的瞬间中包含已删除的瞬间时，关联瞬间到同行，失败
     */
    @Test
    void shouldRejectWholeAdditionWhenAnyMomentIsDeleted() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();
        UUID kept = moment(a, "仍然有效", "2026-11-18T10:00:00Z");
        UUID deleted = moment(a, "已删除的记录", "2026-11-19T10:00:00Z");
        deleteMoment(a, deleted);

        error(addGatheringMoments(a, gathering, kept, deleted), 400, "INVALID_ARGUMENT");

        browseGatheringMoments(a, gathering).andExpect(
                jsonPath("$.data.items").isEmpty());
    }

    /**
     * 同行已结束时，成员关联瞬间到该同行，失败
     */
    @Test
    void shouldRejectAddingMomentsWhenGatheringHasEnded() throws Exception {
        UUID gathering = gathering(a, "旧旅行").ended().members(a).create();
        UUID moment = moment(a, "迟到的记录", "2026-11-18T10:00:00Z");

        error(addGatheringMoments(a, gathering, moment), 400, "GATHERING_ENDED");
        browseGatheringMoments(a, gathering).andExpect(
                jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户不是同行成员时，将自己的瞬间关联到该同行，失败
     */
    @Test
    void shouldRejectAddingMomentsWhenUserIsNotMember() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();
        UUID moment = moment(b, "自己的记录", "2026-11-18T10:00:00Z");

        error(addGatheringMoments(b, gathering, moment), 403, "FORBIDDEN");
        browseGatheringMoments(a, gathering).andExpect(
                jsonPath("$.data.items").isEmpty());
    }

    /**
     * 同行已被解散时，成员将自己的瞬间关联到该同行，失败
     */
    @Test
    void shouldRejectAddingMomentsWhenGatheringIsDissolved() throws Exception {
        UUID gathering = gathering(a, "已解散同行").dissolved().members(a).create();
        UUID moment = moment(a, "旅行照片", "2026-11-18T10:00:00Z");

        error(addGatheringMoments(a, gathering, moment), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 未选择任何瞬间时，成员关联瞬间到同行，失败
     */
    @Test
    void shouldRejectAddingMomentsWhenSelectionIsEmpty() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();

        error(addGatheringMoments(a, gathering), 400, "INVALID_ARGUMENT");
    }

    /**
     * 用户未登录时，将自己的瞬间关联到同行，失败
     */
    @Test
    void shouldRejectAddingMomentsWhenUserIsUnauthenticated() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();
        UUID moment = moment(a, "旅行照片");

        error(addGatheringMoments(null, gathering, moment), 401, "UNAUTHORIZED");
    }
}

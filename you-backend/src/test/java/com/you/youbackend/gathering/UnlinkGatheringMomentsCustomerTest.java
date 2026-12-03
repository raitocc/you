package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-UNLINK-MOMENTS 取消瞬间关联 */
class UnlinkGatheringMomentsCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 瞬间作者移出本人在同行中的部分瞬间时，取消瞬间关联，成功
     */
    @Test
    void shouldRemoveOnlySelectedMomentsWhenAuthorAdjustsContent() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(a, "第二天", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(first, second).create();

        success(removeGatheringMoments(a, gathering, first));

        browseGatheringDetail(a, gathering).andExpect(
                jsonPath("$.data.momentCount").value(1));
        ids(browseGatheringMoments(a, gathering), "id", second);
        ids(browseYours(a), "id", second, first);
    }

    /**
     * 同行管理者移出其他成员关联的瞬间时，取消瞬间关联，失败
     */
    @Test
    void shouldRejectRemovalWhenManagerRemovesAnotherAuthorsMoment() throws Exception {
        UUID own = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID other = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(own, other).create();

        error(removeGatheringMoments(a, gathering, other), 400, "INVALID_ARGUMENT");

        ids(browseGatheringMoments(a, gathering), "id", own, other);
        ids(browseYours(b), "id", other);
    }

    /**
     * 瞬间已移出当前同行时，作者重试取消关联，成功
     */
    @Test
    void shouldKeepStateWhenAuthorRetriesRemoval() throws Exception {
        UUID moment = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a).moments(moment).create();

        success(removeGatheringMoments(a, gathering, moment));
        success(removeGatheringMoments(a, gathering, moment));

        browseGatheringMoments(a, gathering).andExpect(
                jsonPath("$.data.items").isEmpty());
    }

    /**
     * 同行已结束时，作者移出本人在该同行中的瞬间，成功
     */
    @Test
    void shouldRemoveMomentWhenGatheringHasEnded() throws Exception {
        UUID moment = moment(a, "最后一天", "2026-11-20T10:00:00Z");
        UUID gathering = gathering(a, "旧旅行").ended().members(a, b).moments(moment).create();

        success(removeGatheringMoments(a, gathering, moment));

        browseGatheringMoments(a, gathering).andExpect(
                jsonPath("$.data.items").isEmpty());
    }

    /**
     * 非成员移出同行中的瞬间时，取消瞬间关联，失败
     */
    @Test
    void shouldRejectRemovalWhenUserIsNotMember() throws Exception {
        UUID moment = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a).moments(moment).create();

        error(removeGatheringMoments(c, gathering, moment), 403, "FORBIDDEN");
        ids(browseGatheringMoments(a, gathering), "id", moment);
    }

    /**
     * 普通成员移出他人发布的瞬间时，取消瞬间关联，失败
     */
    @Test
    void shouldRejectRemovalWhenOrdinaryMemberRemovesAnotherAuthorsMoment() throws Exception {
        UUID moment = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录").members(a, b).moments(moment).create();

        error(removeGatheringMoments(b, gathering, moment), 400, "INVALID_ARGUMENT");
        ids(browseGatheringMoments(a, gathering), "id", moment);
    }

    /**
     * 同行已被解散时，作者移出本人在该同行中的瞬间，失败
     */
    @Test
    void shouldRejectRemovalWhenGatheringIsDissolved() throws Exception {
        UUID moment = moment(a, "第一天");
        UUID gathering = gathering(a, "已解散同行").dissolved().members(a).create();

        error(removeGatheringMoments(a, gathering, moment), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 用户未登录时，移出本人在同行中的瞬间，失败
     */
    @Test
    void shouldRejectRemovalWhenUserIsUnauthenticated() throws Exception {
        UUID moment = moment(a, "第一天");
        UUID gathering = gathering(a, "旅行记录").members(a).moments(moment).create();

        error(removeGatheringMoments(null, gathering, moment), 401, "UNAUTHORIZED");
    }
}

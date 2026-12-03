package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-UPDATE 编辑同行信息 */
class UpdateGatheringCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 同行管理者修改名称和介绍时，编辑同行信息，成功
     */
    @Test
    void shouldSaveBasicInfoWhenCreatorUpdatesCompleteFields() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录")
                .description("旧的介绍")
                .members(a, b)
                .moments(first, second)
                .create();

        ResultActions result = success(updateGathering(a, gathering, "海边旅行", "新的介绍"));
        result.andExpectAll(
                jsonPath("$.data.name").value("海边旅行"),
                jsonPath("$.data.description").value("新的介绍"),
                jsonPath("$.data.status").value("ONGOING"),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(2));
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.name").value("海边旅行"),
                jsonPath("$.data.description").value("新的介绍"),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.momentCount").value(2));
        ResultActions list = browseGatherings(a);
        ids(list, "id", gathering);
        list.andExpect(jsonPath("$.data.items[0].name").value("海边旅行"));
    }

    /**
     * 同行管理者清空介绍时，编辑同行信息，成功
     */
    @Test
    void shouldClearDescriptionWhenCreatorSubmitsNull() throws Exception {
        UUID gathering = gathering(a, "旅行记录")
                .description("旧的介绍")
                .members(a)
                .create();

        ResultActions result = success(updateGathering(a, gathering, "旅行记录", null));
        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value(nullValue()));
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.memberCount").value(1));
    }

    /**
     * 同行管理者将同行改成与自己另一个同行相同的名称时，编辑同行信息，成功
     */
    @Test
    void shouldAllowDuplicateNameWhenManagerRenamesGathering() throws Exception {
        UUID first = gathering(a, "旅行记录").members(a).create();
        UUID second = gathering(a, "日常记录").members(a).create();

        ResultActions result = success(updateGathering(a, first, "日常记录", null));
        result.andExpectAll(
                jsonPath("$.data.name").value("日常记录"));
        browseGatheringDetail(a, first).andExpect(
                jsonPath("$.data.name").value("日常记录"));
        browseGatheringDetail(a, second).andExpect(
                jsonPath("$.data.name").value("日常记录"));
    }

    /**
     * 同行名称修改为空白时，编辑同行信息，失败
     */
    @Test
    void shouldRejectUpdateWhenNameIsBlank() throws Exception {
        UUID gathering = gathering(a, "旅行记录")
                .description("旧的介绍")
                .members(a)
                .create();

        error(updateGathering(a, gathering, "   ", "新的介绍"), 400, "INVALID_ARGUMENT");
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 普通成员修改同行信息时，编辑同行信息，失败
     */
    @Test
    void shouldRejectUpdateWhenReaderIsNotManager() throws Exception {
        UUID gathering = gathering(a, "旅行记录")
                .description("旧的介绍")
                .members(a, b)
                .create();

        error(updateGathering(b, gathering, "被改名的同行", "被改写的介绍"), 403, "FORBIDDEN");
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 同行已结束时，管理者修改同行介绍，成功
     */
    @Test
    void shouldAllowUpdateWhenGatheringHasEnded() throws Exception {
        UUID gathering = gathering(a, "旧旅行")
                .description("旧的介绍")
                .ended()
                .members(a)
                .create();

        ResultActions result = success(updateGathering(a, gathering, "旧旅行", "补充说明"));
        result.andExpectAll(
                jsonPath("$.data.description").value("补充说明"),
                jsonPath("$.data.status").value("ENDED"));
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.description").value("补充说明"),
                jsonPath("$.data.status").value("ENDED"));
    }

    /**
     * 同行已被解散时，管理者修改同行信息，失败
     */
    @Test
    void shouldRejectUpdateWhenGatheringIsDissolved() throws Exception {
        UUID gathering = gathering(a, "已解散同行")
                .dissolved()
                .members(a)
                .create();

        error(updateGathering(a, gathering, "尝试恢复", "新的介绍"), 404, "GATHERING_NOT_FOUND");
    }

    /**
     * 用户未登录时，修改自己的同行信息，失败
     */
    @Test
    void shouldRejectUpdateWhenUserIsUnauthenticated() throws Exception {
        UUID gathering = gathering(a, "旅行记录").members(a).create();

        error(updateGathering(null, gathering, "海边旅行", "新的介绍"), 401, "UNAUTHORIZED");
    }
}

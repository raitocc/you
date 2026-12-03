package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-CREATE 新建同行 */
class CreateGatheringCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 用户已登录并填写有效名称时，新建同行，成功
     */
    @Test
    void shouldCreateOngoingGatheringWhenNameIsValid() throws Exception {
        ResultActions result = success(createGathering(a, "  旅行记录  ", null));
        UUID gathering = gatheringId(result);

        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.status").value("ONGOING"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.momentCount").value(0),
                jsonPath("$.data.inviteCode").isString());

        ResultActions list = browseGatherings(a);
        ids(list, "id", gathering);
        list.andExpectAll(
                jsonPath("$.data.items[0].name").value("旅行记录"),
                jsonPath("$.data.items[0].status").value("ONGOING"),
                jsonPath("$.data.items[0].creator.id").value(a.toString()),
                jsonPath("$.data.items[0].memberCount").value(1),
                jsonPath("$.data.items[0].momentCount").value(0));
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.status").value("ONGOING"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.momentCount").value(0));
        ids(browseGatheringMembers(a, gathering), "id", a);
    }

    /**
     * 用户已登录并填写介绍时，新建同行，成功
     */
    @Test
    void shouldKeepOptionalDescriptionWhenCreatorProvidesIt() throws Exception {
        ResultActions result = success(createGathering(a, "旅行记录", "三天的行程"));
        UUID gathering = gatheringId(result);

        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的行程"),
                jsonPath("$.data.creator.id").value(a.toString()));
        browseGatheringDetail(a, gathering).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.description").value("三天的行程"),
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.momentCount").value(0));
    }

    /**
     * 创建者已有同名同行时，新建同名同行，成功
     */
    @Test
    void shouldAllowDuplicateNameWhenCreatorAlreadyHasGathering() throws Exception {
        UUID existing = gathering(a, "旅行记录").members(a).create();

        ResultActions result = success(createGathering(a, "旅行记录", null));
        UUID created = gatheringId(result);

        result.andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.momentCount").value(0));
        browseGatheringDetail(a, existing).andExpectAll(
                jsonPath("$.data.name").value("旅行记录"),
                jsonPath("$.data.memberCount").value(1));
        ids(browseGatherings(a), "id", created, existing);
    }

    /**
     * 同行名称为空白时，新建同行，失败
     */
    @Test
    void shouldRejectCreationWhenNameIsBlank() throws Exception {
        error(createGathering(a, "   ", null), 400, "INVALID_ARGUMENT");
        browseGatherings(a).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户未登录时，新建同行，失败
     */
    @Test
    void shouldRejectCreationWhenUserIsUnauthenticated() throws Exception {
        error(createGathering(null, "旅行记录", null), 401, "UNAUTHORIZED");
    }
}

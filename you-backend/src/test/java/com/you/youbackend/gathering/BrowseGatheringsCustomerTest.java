package com.you.youbackend.gathering;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** GATHERING-BROWSE 浏览同行 */
class BrowseGatheringsCustomerTest extends GatheringCustomerTestSupport {
    /**
     * 用户创建或加入多个同行时，浏览本人同行列表，成功
     */
    @Test
    void shouldListOnlyJoinedGatheringsWhenUserOpensGatheringList() throws Exception {
        UUID ongoing = gathering(a, "进行中同行").members(a)
                .createdAt("2026-11-20T10:00:00Z").create();
        UUID ended = gathering(b, "已结束同行").ended().members(a, b)
                .createdAt("2026-11-21T10:00:00Z").create();
        gathering(b, "他人同行").members(b).createdAt("2026-11-22T10:00:00Z").create();
        gathering(a, "已解散同行").dissolved().members(a)
                .createdAt("2026-11-23T10:00:00Z").create();
        gathering(b, "已退出同行").members(b).leftMembers(a)
                .createdAt("2026-11-24T10:00:00Z").create();

        ResultActions list = browseGatherings(a);

        ids(list, "id", ended, ongoing);
        list.andExpectAll(
                jsonPath("$.data.items[0].name").value("已结束同行"),
                jsonPath("$.data.items[0].status").value("ENDED"),
                jsonPath("$.data.items[0].memberCount").value(2),
                jsonPath("$.data.items[1].name").value("进行中同行"),
                jsonPath("$.data.items[1].status").value("ONGOING"),
                jsonPath("$.data.items[1].memberCount").value(1),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 同行包含多名成员和有效瞬间时，浏览本人同行列表并查看卡片摘要，成功
     */
    @Test
    void shouldShowCountsAndDescriptionPreviewWhenGatheringCardIsLoaded() throws Exception {
        UUID first = moment(a, "第一天", "2026-11-18T10:00:00Z");
        UUID second = moment(b, "第二天", "2026-11-19T10:00:00Z");
        UUID deleted = moment(a, "已删除的记录", "2026-11-20T10:00:00Z");
        UUID gathering = gathering(a, "旅行记录")
                .description("三天的旅行")
                .members(a, b)
                .moments(first, second, deleted)
                .create();
        deleteMoment(a, deleted);

        ResultActions list = browseGatherings(a);

        ids(list, "id", gathering);
        list.andExpectAll(
                jsonPath("$.data.items[0].name").value("旅行记录"),
                jsonPath("$.data.items[0].descriptionPreview").value("三天的旅行"),
                jsonPath("$.data.items[0].status").value("ONGOING"),
                jsonPath("$.data.items[0].creator.id").value(a.toString()),
                jsonPath("$.data.items[0].memberCount").value(2),
                jsonPath("$.data.items[0].momentCount").value(2));
    }

    /**
     * 创建时间相同的多个同行跨页浏览时，按游标继续浏览本人同行列表，成功
     */
    @Test
    void shouldContinueByCreationOrderWhenCreationTimesAreEqual() throws Exception {
        UUID first = gathering(a, "较小 ID").members(a)
                .createdAt("2026-11-21T10:00:00Z").create();
        UUID second = gathering(a, "中间 ID").members(a)
                .createdAt("2026-11-21T10:00:00Z").create();
        UUID third = gathering(a, "较大 ID").members(a)
                .createdAt("2026-11-21T10:00:00Z").create();

        ResultActions firstPage = browseGatherings(a, 2, null);

        ids(firstPage, "id", third, second);
        firstPage.andExpect(jsonPath("$.data.hasMore").value(true));

        ResultActions secondPage = browseGatherings(a, 2, data(firstPage).path("nextCursor"));

        ids(secondPage, "id", first);
        secondPage.andExpectAll(
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户没有有效同行时，浏览本人同行列表，成功
     */
    @Test
    void shouldReturnEmptyListWhenUserHasNoJoinedGathering() throws Exception {
        gathering(b, "他人同行").members(b).create();
        gathering(a, "已解散同行").dissolved().members(a).create();
        gathering(b, "已退出同行").members(b).leftMembers(a).create();

        ResultActions list = browseGatherings(a);

        list.andExpectAll(
                jsonPath("$.data.items").isEmpty(),
                jsonPath("$.data.hasMore").value(false),
                jsonPath("$.data.nextCursor").doesNotExist());
    }

    /**
     * 用户未登录时，浏览本人同行列表，失败
     */
    @Test
    void shouldRejectBrowsingGatheringsWhenUserIsUnauthenticated() throws Exception {
        error(gatherings(null), 401, "UNAUTHORIZED");
    }
}

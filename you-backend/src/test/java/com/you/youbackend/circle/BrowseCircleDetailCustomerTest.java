package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-BROWSE-DETAIL 查看圈子详情 */
class BrowseCircleDetailCustomerTest extends CircleCustomerTestSupport {
    /**
     * 普通成员打开圈子详情时，查看圈子信息和成员，成功
     */
    @Test
    void shouldShowCircleInfoAndMembersWhenMemberOpensDetail() throws Exception {
        UUID avatar = image(a);
        UUID c1 = circle(a, "旅行圈")
                .description("三天的行程")
                .avatar(avatar)
                .members(a, b)
                .create();

        browseCircleDetail(b, c1).andExpectAll(
                jsonPath("$.data.id").value(c1.toString()),
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.description").value("三天的行程"),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.memberCount").value(2),
                jsonPath("$.data.isCreator").value(false),
                jsonPath("$.data.inviteEnabled").value(true),
                jsonPath("$.data.avatarFileId").value(avatar.toString()),
                jsonPath("$.data.avatarUrl").isString(),
                jsonPath("$.data.members", hasSize(2)),
                jsonPath("$.data.members[*].user.id", contains(a.toString(), b.toString())),
                jsonPath("$.data.members[0].isCreator").value(true),
                jsonPath("$.data.members[1].isCreator").value(false));
    }

    /**
     * 非成员打开他人圈子详情时，查看圈子详情，失败
     */
    @Test
    void shouldDenyDetailWhenReaderIsNotMember() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(circleDetail(c, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 圈子已被创建者解散时，成员查看该圈子详情，失败
     */
    @Test
    void shouldDenyDetailWhenCircleIsDissolved() throws Exception {
        UUID c1 = circle(a, "已解散圈子").dissolved().members(a, b).create();

        error(circleDetail(b, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 成员已退出圈子时，再次查看该圈子详情，失败
     */
    @Test
    void shouldDenyDetailWhenMemberHasLeft() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).leftMembers(b).create();

        error(circleDetail(b, c1), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 用户未登录时，查看圈子详情，失败
     */
    @Test
    void shouldRejectBrowsingCircleDetailWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a, b).create();

        error(circleDetail(null, c1), 401, "UNAUTHORIZED");
    }
}

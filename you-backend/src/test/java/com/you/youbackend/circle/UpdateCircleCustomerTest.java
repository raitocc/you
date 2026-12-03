package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-UPDATE 编辑圈子信息 */
class UpdateCircleCustomerTest extends CircleCustomerTestSupport {
    /**
     * 圈子创建者修改名称、介绍和头像时，编辑圈子信息，成功
     */
    @Test
    void shouldSaveDisplayInfoWhenCreatorUpdatesCompleteFields() throws Exception {
        UUID oldAvatar = image(a);
        UUID newAvatar = image(a);
        UUID c1 = circle(a, "旅行圈")
                .description("旧的介绍")
                .avatar(oldAvatar)
                .members(a, b)
                .create();

        success(updateCircle(a, c1, "海边圈子", "新的介绍", newAvatar));

        browseCircleDetail(a, c1).andExpectAll(
                jsonPath("$.data.name").value("海边圈子"),
                jsonPath("$.data.description").value("新的介绍"),
                jsonPath("$.data.avatarFileId").value(newAvatar.toString()),
                jsonPath("$.data.memberCount").value(2));

        ResultActions list = browseCircles(a);
        ids(list, "id", c1);
        list.andExpect(jsonPath("$.data.items[0].name").value("海边圈子"));
    }

    /**
     * 圈子创建者清空介绍和头像时，编辑圈子信息，成功
     */
    @Test
    void shouldClearDescriptionAndAvatarWhenCreatorSubmitsNull() throws Exception {
        UUID avatar = image(a);
        UUID c1 = circle(a, "旅行圈")
                .description("旧的介绍")
                .avatar(avatar)
                .members(a)
                .create();

        success(updateCircle(a, c1, "旅行圈", null, null));

        browseCircleDetail(a, c1).andExpectAll(
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").isString());
    }

    /**
     * 圈子创建者将圈子改成与自己另一个圈子相同的名称时，编辑圈子信息，成功
     */
    @Test
    void shouldAllowDuplicateNameWhenCreatorRenamesCircle() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();
        UUID c2 = circle(a, "日常圈").members(a).create();

        success(updateCircle(a, c1, "日常圈", null, null));

        browseCircleDetail(a, c1).andExpect(jsonPath("$.data.name").value("日常圈"));
        browseCircleDetail(a, c2).andExpect(jsonPath("$.data.name").value("日常圈"));
    }

    /**
     * 圈子名称修改为空白时，编辑圈子信息，失败
     */
    @Test
    void shouldRejectUpdateWhenNameIsBlank() throws Exception {
        UUID c1 = circle(a, "旅行圈").description("旧的介绍").members(a).create();

        error(updateCircle(a, c1, "   ", "新的介绍", null), 400, "INVALID_ARGUMENT");

        browseCircleDetail(a, c1).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 普通成员修改圈子信息时，编辑圈子信息，失败
     */
    @Test
    void shouldRejectUpdateWhenReaderIsNotCreator() throws Exception {
        UUID c1 = circle(a, "旅行圈").description("旧的介绍").members(a, b).create();

        error(updateCircle(b, c1, "被改名的圈子", "被改写的介绍", null), 403, "FORBIDDEN");

        browseCircleDetail(a, c1).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.description").value("旧的介绍"));
    }

    /**
     * 提交的替换头像不可用时，编辑圈子信息，失败
     */
    @Test
    void shouldKeepPriorInfoWhenReplacementAvatarIsUnavailable() throws Exception {
        UUID avatar = image(a);
        UUID failed = failedImage(a);
        UUID c1 = circle(a, "旅行圈")
                .description("旧的介绍")
                .avatar(avatar)
                .members(a)
                .create();

        error(updateCircle(a, c1, "海边圈子", "新的介绍", failed), 400, "FILE_NOT_USABLE");

        browseCircleDetail(a, c1).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.description").value("旧的介绍"),
                jsonPath("$.data.avatarFileId").value(avatar.toString()));
    }

    /**
     * 圈子已被解散时，创建者修改圈子信息，失败
     */
    @Test
    void shouldRejectUpdateWhenCircleIsDissolved() throws Exception {
        UUID c1 = circle(a, "已解散圈子").dissolved().members(a).create();

        error(updateCircle(a, c1, "尝试恢复", "新的介绍", null), 404, "CIRCLE_NOT_FOUND");
    }

    /**
     * 用户未登录时，修改自己的圈子信息，失败
     */
    @Test
    void shouldRejectUpdateWhenUserIsUnauthenticated() throws Exception {
        UUID c1 = circle(a, "旅行圈").members(a).create();

        error(updateCircle(null, c1, "海边圈子", "新的介绍", null), 401, "UNAUTHORIZED");
    }
}

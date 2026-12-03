package com.you.youbackend.circle;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** CIRCLE-CREATE 新建圈子 */
class CreateCircleCustomerTest extends CircleCustomerTestSupport {
    /**
     * 用户已登录并填写有效名称时，新建圈子，成功
     */
    @Test
    void shouldCreateCircleWhenNameIsValid() throws Exception {
        UUID circle = newId();

        success(createCircle(a, circle, "  旅行圈  ", null, null));

        ResultActions list = browseCircles(a);
        ids(list, "id", circle);
        list.andExpect(jsonPath("$.data.items[0].name").value("旅行圈"));

        browseCircleDetail(a, circle).andExpectAll(
                jsonPath("$.data.id").value(circle.toString()),
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.description").value(nullValue()),
                jsonPath("$.data.creator.id").value(a.toString()),
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.isCreator").value(true),
                jsonPath("$.data.inviteEnabled").value(true),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").isString(),
                jsonPath("$.data.members", hasSize(1)),
                jsonPath("$.data.members[*].user.id", contains(a.toString())),
                jsonPath("$.data.members[0].isCreator").value(true));

        browseCircleShares(a, circle).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户选择本人已就绪图片作为头像时，新建圈子，成功
     */
    @Test
    void shouldKeepAvatarWhenCreatorUploadsReadyImage() throws Exception {
        UUID avatar = image(a);
        UUID circle = newId();

        success(createCircle(a, circle, "旅行圈", "三天的行程", avatar));

        browseCircleDetail(a, circle).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.description").value("三天的行程"),
                jsonPath("$.data.avatarFileId").value(avatar.toString()),
                jsonPath("$.data.avatarUrl").isString());
    }

    /**
     * 用户已有同名圈子时，新建同名圈子，成功
     */
    @Test
    void shouldAllowDuplicateNameWhenUserCreatesAnotherCircle() throws Exception {
        UUID existing = circle(a, "旅行圈").members(a).create();
        UUID created = newId();

        success(createCircle(a, created, "旅行圈", null, null));

        browseCircleDetail(a, existing).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.memberCount").value(1));
        browseCircleDetail(a, created).andExpectAll(
                jsonPath("$.data.name").value("旅行圈"),
                jsonPath("$.data.memberCount").value(1),
                jsonPath("$.data.isCreator").value(true));
    }

    /**
     * 圈子名称为空白时，新建圈子，失败
     */
    @Test
    void shouldRejectCreationWhenNameIsBlank() throws Exception {
        error(createCircle(a, newId(), "   ", null, null), 400, "INVALID_ARGUMENT");

        browseCircles(a).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 头像图片上传失败时，新建圈子，失败
     */
    @Test
    void shouldRejectCreationWhenAvatarIsUnusable() throws Exception {
        UUID avatar = failedImage(a);

        error(createCircle(a, newId(), "旅行圈", null, avatar), 400, "FILE_NOT_USABLE");

        browseCircles(a).andExpect(jsonPath("$.data.items").isEmpty());
    }

    /**
     * 用户未登录时，新建圈子，失败
     */
    @Test
    void shouldRejectCreationWhenUserIsUnauthenticated() throws Exception {
        error(createCircle(null, newId(), "旅行圈", null, null), 401, "UNAUTHORIZED");
    }
}

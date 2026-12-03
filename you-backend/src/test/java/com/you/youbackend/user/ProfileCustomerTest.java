package com.you.youbackend.user;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** USER-PROFILE 个人资料 */
class ProfileCustomerTest extends UserCustomerTestSupport {
    /**
     * 已登录用户查看本人资料时，查看个人资料，成功
     */
    @Test
    void shouldShowCurrentProfileWhenUserIsAuthenticated() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");

        browseCurrentUser(a).andExpectAll(
                jsonPath("$.data.id").value(a.toString()),
                jsonPath("$.data.username").value("alice_2026"),
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").value(nullValue()),
                jsonPath("$.data.password").doesNotExist(),
                jsonPath("$.data.passwordHash").doesNotExist());
    }

    /**
     * 用户未登录时，查看本人资料，失败
     */
    @Test
    void shouldRejectBrowsingCurrentProfileWhenUserIsUnauthenticated() throws Exception {
        error(currentUser(null), 401, "UNAUTHORIZED");
    }

    /**
     * 用户修改昵称并选择有效头像时，更新个人资料，成功
     */
    @Test
    void shouldUpdateNicknameAndAvatarWhenUserUpdatesProfile() throws Exception {
        UUID avatar = image(a);
        user(a, "alice_2026", "aaaa1111", "小橘");

        ResultActions result = success(updateProfile(a, "  新昵称  ", avatar));
        result.andExpectAll(
                jsonPath("$.data.id").value(a.toString()),
                jsonPath("$.data.username").value("alice_2026"),
                jsonPath("$.data.nickname").value("新昵称"),
                jsonPath("$.data.avatarFileId").value(avatar.toString()),
                jsonPath("$.data.avatarUrl").isString());

        browseCurrentUser(a).andExpectAll(
                jsonPath("$.data.id").value(a.toString()),
                jsonPath("$.data.username").value("alice_2026"),
                jsonPath("$.data.nickname").value("新昵称"),
                jsonPath("$.data.avatarFileId").value(avatar.toString()),
                jsonPath("$.data.avatarUrl").isString());
    }

    /**
     * 用户移除头像并保留昵称时，更新个人资料，成功
     */
    @Test
    void shouldClearAvatarWhenUserSubmitsNull() throws Exception {
        UUID avatar = image(a);
        user(a, "alice_2026", "aaaa1111", "小橘", avatar);

        success(updateProfile(a, "小橘", null)).andExpectAll(
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").value(nullValue()));

        browseCurrentUser(a).andExpectAll(
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").value(nullValue()));
    }

    /**
     * 用户将昵称改成其他账号已使用的昵称时，更新个人资料，成功
     */
    @Test
    void shouldAllowDuplicateNicknameWhenUserUpdatesProfile() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");
        user(b, "bob_2026", "bbbb1111", "阿橘");

        success(updateProfile(a, "阿橘", null)).andExpect(jsonPath("$.data.nickname").value("阿橘"));

        browseCurrentUser(a).andExpect(jsonPath("$.data.nickname").value("阿橘"));
        browseCurrentUser(b).andExpect(jsonPath("$.data.nickname").value("阿橘"));
    }

    /**
     * 用户将昵称修改为空白时，更新个人资料，失败
     */
    @Test
    void shouldRejectUpdateWhenNicknameIsBlank() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");

        error(updateProfile(a, "   ", null), 400, "INVALID_ARGUMENT");

        browseCurrentUser(a).andExpectAll(
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(nullValue()));
    }

    /**
     * 用户提交不可用的替换头像时，更新个人资料，失败
     */
    @Test
    void shouldKeepOldAvatarWhenReplacementIsUnusable() throws Exception {
        UUID avatar = image(a);
        UUID failed = failedImage(a);
        user(a, "alice_2026", "aaaa1111", "小橘", avatar);

        error(updateProfile(a, "新昵称", failed), 400, "FILE_NOT_USABLE");

        browseCurrentUser(a).andExpectAll(
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(avatar.toString()));
    }

    /**
     * 用户未登录时，修改个人资料，失败
     */
    @Test
    void shouldRejectUpdateWhenUserIsUnauthenticated() throws Exception {
        error(updateProfile(null, "新昵称", null), 401, "UNAUTHORIZED");
    }

    /**
     * 用户已更新昵称和头像时，其他成员查看成员列表，成功
     */
    @Test
    void shouldExposeOnlyPublicProfileWhenOtherUserReadsMemberList() throws Exception {
        UUID avatar = image(a);
        user(a, "alice_2026", "aaaa1111", "公开昵称", avatar);
        user(b, "bob_2026", "bbbb1111", "阿橘");
        UUID gathering = gathering(a, a, b);

        ResultActions members = browseGatheringMembers(b, gathering);
        ids(members, "id", a, b);
        members.andExpectAll(
                jsonPath("$.data.items[0].nickname").value("公开昵称"),
                jsonPath("$.data.items[0].avatarUrl").isString(),
                jsonPath("$.data.items[0].username").doesNotExist(),
                jsonPath("$.data.items[1].nickname").value("阿橘"),
                jsonPath("$.data.items[1].avatarUrl").value(nullValue()),
                jsonPath("$.data.items[1].username").doesNotExist());
    }
}

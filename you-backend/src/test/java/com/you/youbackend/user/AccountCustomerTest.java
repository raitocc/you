package com.you.youbackend.user;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** USER-ACCOUNT 账号 */
class AccountCustomerTest extends UserCustomerTestSupport {
    /**
     * 未登录用户填写有效注册信息时，注册并登录账号，成功
     */
    @Test
    void shouldRegisterAndLoginWhenCredentialsAreValid() throws Exception {
        ResultActions registered = success(register("New_Alice_2026", "aaaa1111", "  小橘  "));
        registered.andExpectAll(
                jsonPath("$.data.username").value("new_alice_2026"),
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").value(nullValue()),
                jsonPath("$.data.password").doesNotExist(),
                jsonPath("$.data.passwordHash").doesNotExist());

        ResultActions session = success(login("New_Alice_2026", "aaaa1111"));
        String token = data(session).path("accessToken").asString();
        session.andExpectAll(
                jsonPath("$.data.accessToken").isString(),
                jsonPath("$.data.tokenType").value("Bearer"),
                jsonPath("$.data.expiresAt").isString(),
                jsonPath("$.data.user.username").value("new_alice_2026"),
                jsonPath("$.data.user.nickname").value("小橘"),
                jsonPath("$.data.password").doesNotExist());

        browseCurrentUserWithToken(token).andExpectAll(
                jsonPath("$.data.username").value("new_alice_2026"),
                jsonPath("$.data.nickname").value("小橘"),
                jsonPath("$.data.avatarFileId").value(nullValue()),
                jsonPath("$.data.avatarUrl").value(nullValue()));
    }

    /**
     * 用户使用已有账号的昵称注册时，注册账号，成功
     */
    @Test
    void shouldAllowDuplicateNicknameWhenRegisteringAnotherAccount() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");

        success(register("bob_2026", "bbbb1111", "小橘")).andExpectAll(
                jsonPath("$.data.username").value("bob_2026"),
                jsonPath("$.data.nickname").value("小橘"));
    }

    /**
     * 注册使用的账号标识已被占用时，注册账号，失败
     */
    @Test
    void shouldRejectRegistrationWhenUsernameAlreadyExists() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");

        error(register("ALICE_2026", "bbbb1111", "另一个昵称"), 409, "USERNAME_ALREADY_EXISTS");
        success(login("alice_2026", "aaaa1111")).andExpect(
                jsonPath("$.data.user.username").value("alice_2026"));
    }

    /**
     * 注册账号不符合用户名格式时，注册账号，失败
     */
    @Test
    void shouldRejectRegistrationWhenUsernameFormatIsInvalid() throws Exception {
        error(register("1alice", "aaaa1111", "小橘"), 400, "INVALID_ARGUMENT");
    }

    /**
     * 注册密码不包含数字时，注册账号，失败
     */
    @Test
    void shouldRejectRegistrationWhenPasswordIsWeak() throws Exception {
        error(register("new_alice_2026", "abcdefgh", "小橘"), 400, "INVALID_ARGUMENT");
    }

    /**
     * 注册昵称为空白时，注册账号，失败
     */
    @Test
    void shouldRejectRegistrationWhenNicknameIsBlank() throws Exception {
        error(register("new_alice_2026", "aaaa1111", "   "), 400, "INVALID_ARGUMENT");
    }

    /**
     * 用户使用不同大小写的账号标识登录时，登录账号，成功
     */
    @Test
    void shouldLoginWhenUsernameCaseDiffers() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");

        ResultActions session = success(login("ALICE_2026", "aaaa1111"));
        String token = data(session).path("accessToken").asString();
        session.andExpectAll(
                jsonPath("$.data.tokenType").value("Bearer"),
                jsonPath("$.data.accessToken").isString(),
                jsonPath("$.data.user.username").value("alice_2026"),
                jsonPath("$.data.user.nickname").value("小橘"),
                jsonPath("$.data.password").doesNotExist());

        browseCurrentUserWithToken(token).andExpectAll(
                jsonPath("$.data.username").value("alice_2026"),
                jsonPath("$.data.nickname").value("小橘"));
    }

    /**
     * 用户输入错误密码时，登录账号，失败
     */
    @Test
    void shouldRejectLoginWhenPasswordIsWrong() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");

        error(login("alice_2026", "bbbb1111"), 401, "INVALID_CREDENTIALS");
    }

    /**
     * 登录账号不存在时，登录账号，失败
     */
    @Test
    void shouldRejectLoginWhenUsernameDoesNotExist() throws Exception {
        error(login("nobody_2026", "aaaa1111"), 401, "INVALID_CREDENTIALS");
    }

    /**
     * 登录账号不符合用户名格式时，登录账号，失败
     */
    @Test
    void shouldRejectLoginWhenUsernameFormatIsInvalid() throws Exception {
        error(login("1alice", "aaaa1111"), 400, "INVALID_ARGUMENT");
    }

    /**
     * 用户退出登录时，当前访问令牌立即失效，成功
     */
    @Test
    void shouldInvalidateTokenWhenUserLogsOut() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");
        String token = data(success(login("alice_2026", "aaaa1111"))).path("accessToken").asString();

        success(logout(token));
        error(currentUserWithToken(token), 401, "UNAUTHORIZED");
    }

    /**
     * 同一账号存在两个登录会话时，退出其中一个会话，成功
     */
    @Test
    void shouldKeepOtherSessionWhenOneTokenLogsOut() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");
        String first = data(success(login("alice_2026", "aaaa1111"))).path("accessToken").asString();
        String second = data(success(login("alice_2026", "aaaa1111"))).path("accessToken").asString();

        success(logout(first));
        error(currentUserWithToken(first), 401, "UNAUTHORIZED");
        browseCurrentUserWithToken(second).andExpect(jsonPath("$.data.username").value("alice_2026"));
    }

    /**
     * 访问令牌已退出登录时，再次退出登录，失败
     */
    @Test
    void shouldRejectRepeatedLogoutWhenTokenIsRevoked() throws Exception {
        user(a, "alice_2026", "aaaa1111", "小橘");
        String token = data(success(login("alice_2026", "aaaa1111"))).path("accessToken").asString();

        success(logout(token));
        error(logout(token), 401, "UNAUTHORIZED");
    }

    /**
     * 用户未登录时，退出登录，失败
     */
    @Test
    void shouldRejectLogoutWhenTokenIsMissing() throws Exception {
        error(request(null, post("/auth/logout")), 401, "UNAUTHORIZED");
    }

    /**
     * 用户携带无效访问令牌时，查看本人资料，失败
     */
    @Test
    void shouldRejectCurrentUserWhenTokenIsInvalid() throws Exception {
        error(currentUserWithToken("invalid-token"), 401, "UNAUTHORIZED");
    }
}

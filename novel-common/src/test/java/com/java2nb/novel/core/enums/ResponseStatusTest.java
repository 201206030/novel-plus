package com.java2nb.novel.core.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ResponseStatus 单元测试：业务码唯一性与分段约定。
 */
class ResponseStatusTest {

    @Test
    void allCodes_shouldBeUnique() {
        long distinct = java.util.Arrays.stream(ResponseStatus.values())
            .mapToInt(ResponseStatus::getCode)
            .distinct()
            .count();
        assertEquals(ResponseStatus.values().length, distinct, "业务码不能重复");
    }

    @Test
    void keyCodes_shouldKeepStableValues() {
        assertEquals(1001, ResponseStatus.NO_LOGIN.getCode());
        assertEquals(1002, ResponseStatus.VEL_CODE_ERROR.getCode());
        assertEquals(5004, ResponseStatus.INDEX_PUBLISH_TIME_INVALID.getCode());
        assertEquals(7011, ResponseStatus.AI_RATE_LIMIT.getCode());
        assertEquals(11001, ResponseStatus.BOOK_SOURCE_EMPTY.getCode());
    }

    @Test
    void allStatuses_shouldHaveNonBlankMessage() {
        for (ResponseStatus status : ResponseStatus.values()) {
            assertNotNull(status.getMsg(), status.name());
            assertFalse(status.getMsg().isBlank(), status.name());
        }
    }

    @Test
    void noLogin_shouldMatchFlutterClientContract() {
        // novel-app-flutter AppConfig.codeUnauthorized = 1001，前后端契约必须一致
        assertEquals(1001, ResponseStatus.NO_LOGIN.getCode());
        assertEquals("未登录或登录失效！", ResponseStatus.NO_LOGIN.getMsg());
    }

    @Test
    void valueOf_shouldResolveKnownNames() {
        assertEquals(ResponseStatus.NO_LOGIN, ResponseStatus.valueOf("NO_LOGIN"));
        assertThrows(IllegalArgumentException.class, () -> ResponseStatus.valueOf("NOT_EXISTS"));
    }
}

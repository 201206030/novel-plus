package com.java2nb.novel.core.bean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 登录用户信息载体单元测试。
 */
class UserDetailsTest {

    @Test
    @DisplayName("默认构造所有字段为 null")
    void defaultConstructor() {
        UserDetails details = new UserDetails();
        assertThat(details.getId()).isNull();
        assertThat(details.getUsername()).isNull();
        assertThat(details.getNickName()).isNull();
    }

    @Test
    @DisplayName("getter/setter 往返一致")
    void getterSetterRoundTrip() {
        UserDetails details = new UserDetails();
        details.setId(1L);
        details.setUsername("13812345678");
        details.setNickName("书友123");

        assertThat(details.getId()).isEqualTo(1L);
        assertThat(details.getUsername()).isEqualTo("13812345678");
        assertThat(details.getNickName()).isEqualTo("书友123");
    }

    @Test
    @DisplayName("@Data 生成 equals/hashCode/toString")
    void equalsHashCodeToString() {
        UserDetails a = new UserDetails();
        a.setId(1L);
        a.setUsername("u");
        a.setNickName("n");

        UserDetails b = new UserDetails();
        b.setId(1L);
        b.setUsername("u");
        b.setNickName("n");

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a.toString()).contains("id=1", "username=u", "nickName=n");

        b.setNickName("other");
        assertThat(a).isNotEqualTo(b);
    }
}

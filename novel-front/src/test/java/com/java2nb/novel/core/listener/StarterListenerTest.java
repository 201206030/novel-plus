package com.java2nb.novel.core.listener;

import com.java2nb.novel.core.config.WebsiteProperties;
import com.java2nb.novel.entity.WebsiteInfo;
import com.java2nb.novel.mapper.WebsiteInfoMapper;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 启动监听器单元测试。
 *
 * <p>覆盖：库中有站点信息时直接注入；库中无数据时按配置项兜底构造。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StarterListenerTest {

    @Mock
    private ServletContext servletContext;

    @Mock
    private WebsiteInfoMapper websiteInfoMapper;

    private WebsiteProperties websiteProperties;

    private StarterListener listener;

    @BeforeEach
    void setUp() {
        websiteProperties = new WebsiteProperties();
        websiteProperties.setName("小说精品屋");
        websiteProperties.setDomain("http://novel.example.com");
        websiteProperties.setKeyword("小说,免费小说");
        websiteProperties.setDescription("小说精品屋描述");
        websiteProperties.setQq("123456");
        listener = new StarterListener(websiteProperties, websiteInfoMapper);
    }

    @Test
    @DisplayName("库中存在站点信息时直接注入该对象")
    void onStartupUseDbWebsiteInfo() {
        WebsiteInfo websiteInfo = new WebsiteInfo();
        websiteInfo.setId(1L);
        websiteInfo.setName("库里的站点名");
        when(websiteInfoMapper.selectByPrimaryKey(1L)).thenReturn(Optional.of(websiteInfo));

        listener.onStartup(servletContext);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(servletContext).setAttribute(eq("website"), captor.capture());
        assertThat(captor.getValue()).isSameAs(websiteInfo);
    }

    @Test
    @DisplayName("库中无站点信息时用配置项兜底，并写入默认 Logo 路径")
    void onStartupFallbackToProperties() {
        when(websiteInfoMapper.selectByPrimaryKey(1L)).thenReturn(Optional.empty());

        listener.onStartup(servletContext);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(servletContext).setAttribute(eq("website"), captor.capture());
        WebsiteInfo website = (WebsiteInfo) captor.getValue();
        assertThat(website.getName()).isEqualTo("小说精品屋");
        assertThat(website.getDomain()).isEqualTo("http://novel.example.com");
        assertThat(website.getKeyword()).isEqualTo("小说,免费小说");
        assertThat(website.getDescription()).isEqualTo("小说精品屋描述");
        assertThat(website.getQq()).isEqualTo("123456");
        assertThat(website.getLogo()).isEqualTo("/images/logo.png");
        assertThat(website.getLogoDark()).isEqualTo("/images/logo_white.png");
    }

    @Test
    @DisplayName("固定按主键 1 查询站点信息")
    void onStartupQueryPrimaryKeyOne() {
        when(websiteInfoMapper.selectByPrimaryKey(1L)).thenReturn(Optional.empty());

        listener.onStartup(servletContext);

        verify(websiteInfoMapper).selectByPrimaryKey(1L);
    }
}

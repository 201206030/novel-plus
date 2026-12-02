package com.java2nb.novel.controller;

import com.java2nb.novel.core.bean.UserDetails;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.core.upload.UploadApiRateLimiter;
import com.java2nb.novel.core.utils.JwtTokenUtil;
import com.java2nb.novel.service.FileService;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * FileController 集成测试：验证码图片生成与图片上传的登录/限流/成功路径。
 */
class FileControllerIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final Long USER_ID = 1001L;

    private CacheService cacheService;
    private UploadApiRateLimiter rateLimiter;
    private FileService fileService;
    private JwtTokenUtil jwtTokenUtil;
    private FileController controller;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws Exception {
        cacheService = mock(CacheService.class);
        rateLimiter = mock(UploadApiRateLimiter.class);
        fileService = mock(FileService.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);

        UserDetails user = new UserDetails();
        user.setId(USER_ID);
        when(jwtTokenUtil.getUserDetailsFromToken(TOKEN)).thenReturn(user);

        controller = new FileController(cacheService, rateLimiter, fileService);
        controller.setJwtTokenUtil(jwtTokenUtil);
        Field pathField = FileController.class.getDeclaredField("picSavePath");
        pathField.setAccessible(true);
        pathField.set(controller, "/test/pic");

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private MockHttpServletRequest loggedIn() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", TOKEN);
        return request;
    }

    @Test
    void 生成验证码_输出JPEG并写入缓存() throws Exception {
        mockMvc.perform(get("/file/getVerify"))
            .andExpect(status().isOk())
            .andExpect(header().string("Pragma", "No-cache"))
            .andExpect(header().string("Cache-Control", "no-cache"));
        verify(cacheService).set(contains("randomValidateCodeKey:"), anyString(), eq(300L));
    }

    @Test
    void 图片上传_未登录抛出业务异常() {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2});
        assertThrows(BusinessException.class,
            () -> controller.upload(file, new MockHttpServletRequest()));
        verifyNoInteractions(rateLimiter, fileService);
    }

    @Test
    void 图片上传_限流时抛出业务异常() {
        when(rateLimiter.tryAcquire(USER_ID)).thenReturn(false);
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2});
        assertThrows(BusinessException.class, () -> controller.upload(file, loggedIn()));
        verifyNoInteractions(fileService);
    }

    @Test
    void 图片上传_正常路径返回图片地址() throws Exception {
        when(rateLimiter.tryAcquire(USER_ID)).thenReturn(true);
        when(fileService.uploadFile(any(MockMultipartFile.class), eq("/test/pic")))
            .thenReturn("https://pic/a.png");

        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2});
        mockMvc.perform(multipart("/file/picUpload").file(file).header("Authorization", TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").value("https://pic/a.png"));
        verify(fileService).uploadFile(any(MockMultipartFile.class), eq("/test/pic"));
    }

    @Test
    void 图片上传_缺少file参数返回400() throws Exception {
        mockMvc.perform(multipart("/file/picUpload").header("Authorization", TOKEN))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(fileService);
    }
}

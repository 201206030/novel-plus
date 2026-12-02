package com.java2nb.novel.service.impl;

import com.aliyun.oss.OSSClient;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.CreateBucketRequest;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import com.java2nb.novel.core.config.OssProperties;
import com.java2nb.novel.core.utils.Constants;
import com.java2nb.novel.core.utils.FileUtil;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * OssFileServiceImpl 集成测试：通过 mockConstruction 拦截 OSS 客户端构造，
 * 验证默认图片短路、桶创建、上传 URL 拼接及异常兜底。
 */
class OssFileServiceImplIntegrationTest {

    private OssProperties props;
    private OssFileServiceImpl service;

    @BeforeEach
    void setUp() {
        props = mock(OssProperties.class);
        when(props.getEndpoint()).thenReturn("https://oss.example.com");
        when(props.getKeyId()).thenReturn("key-id");
        when(props.getKeySecret()).thenReturn("key-secret");
        when(props.getBucketName()).thenReturn("my-bucket");
        when(props.getWebUrl()).thenReturn("https://cdn.example.com");
        service = new OssFileServiceImpl(props);
    }

    @Test
    void 默认图片路径不触发OSS上传() {
        try (var fileUtilMock = mockStatic(FileUtil.class);
             var ossMock = mockConstruction(OSSClient.class)) {
            fileUtilMock.when(() -> FileUtil.network2Local(anyString(), anyString(), anyString()))
                .thenReturn("/images/default.gif");

            String result = service.transFile("https://x.com/default.gif", "/data");

            assertEquals("/images/default.gif", result);
            assertEquals(0, ossMock.constructed().size());
        }
    }

    @Test
    void 本地图片上传到OSS并拼接CDN地址() {
        try (var fileUtilMock = mockStatic(FileUtil.class);
             var ossMock = mockConstruction(OSSClient.class, (client, context) -> {
                 when(client.doesBucketExist("my-bucket")).thenReturn(true);
                 when(client.putObject(any(PutObjectRequest.class))).thenReturn(new PutObjectResult());
             })) {
            fileUtilMock.when(() -> FileUtil.network2Local(anyString(), anyString(), anyString()))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "a.png");

            String result = service.transFile("https://x.com/a.png", "/data");

            assertEquals("https://cdn.example.com/localPic/a.png", result);
            OSSClient client = ossMock.constructed().get(0);
            verify(client).putObject(any(PutObjectRequest.class));
            verify(client).setBucketAcl("my-bucket", CannedAccessControlList.PublicRead);
            verify(client).shutdown();
        }
    }

    @Test
    void 桶不存在时先创建桶再上传() {
        try (var fileUtilMock = mockStatic(FileUtil.class);
             var ossMock = mockConstruction(OSSClient.class, (client, context) -> {
                 when(client.doesBucketExist("my-bucket")).thenReturn(false);
                 when(client.putObject(any(PutObjectRequest.class))).thenReturn(new PutObjectResult());
             })) {
            fileUtilMock.when(() -> FileUtil.network2Local(anyString(), anyString(), anyString()))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "b.png");

            String result = service.transFile("https://x.com/b.png", "/data");

            assertEquals("https://cdn.example.com/localPic/b.png", result);
            OSSClient client = ossMock.constructed().get(0);
            verify(client).createBucket(any(CreateBucketRequest.class));
            verify(client).putObject(any(PutObjectRequest.class));
        }
    }

    @Test
    void OSS上传异常时transFile返回默认图片() {
        try (var fileUtilMock = mockStatic(FileUtil.class);
             var ossMock = mockConstruction(OSSClient.class, (client, context) -> {
                 when(client.doesBucketExist(anyString())).thenThrow(new RuntimeException("oss down"));
             })) {
            fileUtilMock.when(() -> FileUtil.network2Local(anyString(), anyString(), anyString()))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "c.png");

            String result = service.transFile("https://x.com/c.png", "/data");

            assertEquals("/images/default.gif", result);
            verify(ossMock.constructed().get(0)).shutdown();
        }
    }

    @Test
    void 上传文件成功时返回OSS地址() {
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "d.png", "image/png", new byte[]{1});
        try (var fileUtilMock = mockStatic(FileUtil.class);
             var ossMock = mockConstruction(OSSClient.class, (client, context) -> {
                 when(client.doesBucketExist("my-bucket")).thenReturn(true);
                 when(client.putObject(any(PutObjectRequest.class))).thenReturn(new PutObjectResult());
             })) {
            fileUtilMock.when(() -> FileUtil.multipart2Local(file, "/data", Constants.LOCAL_PIC_PREFIX))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "d.png");

            String result = service.uploadFile(file, "/data");

            assertEquals("https://cdn.example.com/localPic/d.png", result);
            verify(ossMock.constructed().get(0)).putObject(any(PutObjectRequest.class));
        }
    }

    @Test
    void 上传结果为null时抛出文件上传失败异常() {
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "e.png", "image/png", new byte[]{1});
        try (var fileUtilMock = mockStatic(FileUtil.class);
             var ossMock = mockConstruction(OSSClient.class, (client, context) -> {
                 when(client.doesBucketExist("my-bucket")).thenReturn(true);
                 when(client.putObject(any(PutObjectRequest.class))).thenReturn(null);
             })) {
            fileUtilMock.when(() -> FileUtil.multipart2Local(file, "/data", Constants.LOCAL_PIC_PREFIX))
                .thenReturn(Constants.LOCAL_PIC_PREFIX + "e.png");

            assertThrows(BusinessException.class, () -> service.uploadFile(file, "/data"));
            verify(ossMock.constructed().get(0)).shutdown();
        }
    }
}

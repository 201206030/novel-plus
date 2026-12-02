package com.java2nb.novel.core.advice;

import com.java2nb.novel.core.enums.ResponseStatus;
import io.github.xxyopen.model.resp.RestResult;
import io.github.xxyopen.model.resp.SysResultCode;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.web.servlet.ModelAndView;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CommonExceptionHandler 单元测试：参数绑定异常、业务异常与兜底异常在
 * JSON 请求和页面请求下的不同返回形态。
 */
class CommonExceptionHandlerTest {

    private final CommonExceptionHandler handler = new CommonExceptionHandler();

    @Test
    void 参数绑定异常返回参数错误码() {
        BindException ex = new BindException(new BeanPropertyBindingResult(new Object(), "form"));

        RestResult<Void> result = handler.handlerBindException(ex);

        assertEquals(SysResultCode.PARAM_ERROR.getCode(), result.getCode());
    }

    @Test
    void 业务异常返回对应业务码且HTTP状态为200() {
        BusinessException ex = new BusinessException(ResponseStatus.NO_LOGIN);

        ResponseEntity<RestResult<Void>> response = handler.handlerBusinessException(ex);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertNotNull(response.getBody());
        assertEquals(ResponseStatus.NO_LOGIN.getCode(), response.getBody().getCode());
    }

    @Test
    void JSON请求兜底异常返回错误响应体() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept", MediaType.APPLICATION_JSON_VALUE);

        Object result = handler.handleException(request, new IllegalStateException("boom"));

        assertInstanceOf(RestResult.class, result);
        assertNotEquals(200, ((RestResult<?>) result).getCode());
    }

    @Test
    void 页面请求兜底异常跳转404视图() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept", MediaType.TEXT_HTML_VALUE);

        Object result = handler.handleException(request, new IllegalStateException("boom"));

        assertInstanceOf(ModelAndView.class, result);
        assertEquals("404", ((ModelAndView) result).getViewName());
    }

    @Test
    void 无Accept头按页面请求处理() {
        Object result = handler.handleException(new MockHttpServletRequest(), new RuntimeException("boom"));

        assertInstanceOf(ModelAndView.class, result);
    }
}

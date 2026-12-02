package com.java2nb.novel.controller;

import com.java2nb.novel.core.security.AdminLoginUser;
import com.java2nb.novel.service.AdminAuthService;
import com.java2nb.novel.service.SysManageService;
import io.github.xxyopen.model.page.PageBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * SysManageController 集成测试：登录信息、系统用户、角色与菜单管理。
 */
class SysManageControllerIntegrationTest {

    private SysManageService sysManageService;
    private AdminAuthService adminAuthService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sysManageService = mock(SysManageService.class);
        adminAuthService = mock(AdminAuthService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new SysManageController(sysManageService, adminAuthService))
            .setMessageConverters(new MappingJackson2HttpMessageConverter())
            .build();
    }

    private AdminLoginUser loginUser() {
        return new AdminLoginUser(1L, "admin", "超级管理员", "pwd", List.of(), true);
    }

    @Test
    void 登录信息返回用户名与超级管理员标记() throws Exception {
        when(adminAuthService.current()).thenReturn(loginUser());

        mockMvc.perform(get("/sys/auth/info"))
            .andExpect(jsonPath("$.data.username").value("admin"))
            .andExpect(jsonPath("$.data.displayName").value("超级管理员"))
            .andExpect(jsonPath("$.data.superAdmin").value(true));
    }

    @Test
    void 未登录时登录信息为空对象() throws Exception {
        when(adminAuthService.current()).thenReturn(null);

        mockMvc.perform(get("/sys/auth/info"))
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.username").doesNotExist());
    }

    @Test
    void 修改本人密码传递旧新密码() throws Exception {
        mockMvc.perform(post("/sys/auth/changePassword").param("oldPassword", "old").param("newPassword", "new"))
            .andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).changeOwnPassword("old", "new");
    }

    @Test
    void 系统用户列表按关键字与状态筛选() throws Exception {
        when(sysManageService.userList("admin", (byte) 1, 1, 10))
            .thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/sys/user/list").param("keyword", "admin").param("status", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).userList("admin", (byte) 1, 1, 10);
    }

    @Test
    void 系统用户详情与角色信息() throws Exception {
        when(sysManageService.userRoles(1L)).thenReturn(Map.of("roleIds", List.of()));

        mockMvc.perform(get("/sys/user/get").param("id", "1")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/sys/user/roles").param("id", "1")).andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).userGet(1L);
        verify(sysManageService).userRoles(1L);
    }

    @Test
    void 新增系统用户组装VO并委托() throws Exception {
        mockMvc.perform(post("/sys/user/save").param("username", "editor").param("password", "pwd")
                .param("name", "编辑").param("email", "e@x.com").param("mobile", "13800000000")
                .param("status", "1"))
            .andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).userCreate(argThat(u -> "editor".equals(u.getUsername())
            && "编辑".equals(u.getName()) && Byte.valueOf((byte) 1).equals(u.getStatus())));
    }

    @Test
    void 修改系统用户时带上用户ID() throws Exception {
        mockMvc.perform(post("/sys/user/update").param("id", "2").param("username", "editor"))
            .andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).userUpdate(argThat(u -> Long.valueOf(2L).equals(u.getUserId())));
    }

    @Test
    void 用户状态与删除委托() throws Exception {
        mockMvc.perform(post("/sys/user/status").param("id", "2").param("status", "0"))
            .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/sys/user/remove").param("id", "2")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/sys/user/batchRemove").param("ids", "2,3")).andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).userStatus(2L, (byte) 0);
        verify(sysManageService).userRemove("2");
        verify(sysManageService).userRemove("2,3");
    }

    @Test
    void 分配用户角色() throws Exception {
        mockMvc.perform(post("/sys/user/assignRoles").param("userId", "2").param("roleIds", "1,2"))
            .andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).userAssignRoles(2L, "1,2");
    }

    @Test
    void 角色列表与详情() throws Exception {
        when(sysManageService.roleList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));

        mockMvc.perform(get("/sys/role/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/sys/role/get").param("id", "1")).andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).roleList(null, 1, 10);
        verify(sysManageService).roleGet(1L);
    }

    @Test
    void 角色菜单授权数据() throws Exception {
        when(sysManageService.roleMenus(1L)).thenReturn(Map.of("menus", List.of()));

        mockMvc.perform(get("/sys/role/menus").param("id", "1")).andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).roleMenus(1L);
    }

    @Test
    void 新增角色组装VO并委托() throws Exception {
        mockMvc.perform(post("/sys/role/save").param("roleName", "编辑").param("roleSign", "editor")
                .param("remark", "内容编辑"))
            .andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).roleCreate(any());
    }

    @Test
    void 菜单列表与父级下拉() throws Exception {
        when(sysManageService.menuList(null, 1, 10)).thenReturn(new PageBean<>(1, 10, 0, List.of()));
        when(sysManageService.menuParents()).thenReturn(List.of());

        mockMvc.perform(get("/sys/menu/list")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/sys/menu/parents")).andExpect(jsonPath("$.code").value(200));

        verify(sysManageService).menuList(null, 1, 10);
        verify(sysManageService).menuParents();
    }
}

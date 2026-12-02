package com.java2nb.novel.core.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.generator.config.Configuration;
import org.mybatis.generator.config.Context;
import org.mybatis.generator.config.xml.ConfigurationParser;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Generator 单元测试：验证其 main 依赖的 MBG 配置可被正确加载与解析。
 * 不直接执行 main，避免向 src/main/java 写回生成代码。
 */
class GeneratorTest {

    @Test
    @DisplayName("generatorConfig资源存在且可被MBG解析")
    void generatorConfig_shouldBeParseable() throws Exception {
        InputStream is = Generator.class.getResourceAsStream("/mybatis/generatorConfig.xml");
        assertNotNull(is, "MBG 配置文件应存在于 classpath");
        try (is) {
            List<String> warnings = new ArrayList<>();
            Configuration config = new ConfigurationParser(warnings).parseConfiguration(is);

            List<Context> contexts = config.getContexts();
            assertEquals(1, contexts.size());
            Context context = contexts.get(0);
            assertEquals("springboot-base", context.getId());
            assertEquals("MyBatis3DynamicSql", context.getTargetRuntime());
            assertEquals("com.java2nb.novel.entity",
                context.getJavaModelGeneratorConfiguration().getTargetPackage());
            assertEquals("novel-common/src/main/java",
                context.getJavaModelGeneratorConfiguration().getTargetProject());
        }
    }

    @Test
    @DisplayName("Generator类可被实例化且main方法存在")
    void generator_shouldExposeMainMethod() throws Exception {
        assertNotNull(new Generator());
        assertNotNull(Generator.class.getMethod("main", String[].class));
    }
}

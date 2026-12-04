package com.itzw.assistant;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Spring 容器启动冒烟测试。
 *
 * 需要真实 MySQL 连接（配置了 DB_USERNAME / DB_PASSWORD 且数据库已建表）才能通过，
 * 因此在面向仓库展示的默认测试套件中禁用。
 * 本地有数据库时，去掉 @Disabled 即可手动验证容器能否完整启动。
 */
@Disabled("需要本地 MySQL 环境；默认测试套件只跑不依赖外部资源的单元测试")
@SpringBootTest
class MentalHealthAssistantApplicationTests {

	@Test
	void contextLoads() {
	}

}

package com.discovery.healthcare.admin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestJwtDecoderConfig.class)
class AdminServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}

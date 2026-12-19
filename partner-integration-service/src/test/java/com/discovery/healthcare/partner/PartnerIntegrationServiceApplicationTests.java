package com.discovery.healthcare.partner;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
	"eureka.client.enabled=false"
})
class PartnerIntegrationServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}

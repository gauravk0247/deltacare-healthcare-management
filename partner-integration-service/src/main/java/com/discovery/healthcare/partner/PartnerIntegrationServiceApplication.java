package com.discovery.healthcare.partner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class PartnerIntegrationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PartnerIntegrationServiceApplication.class, args);
	}

}

package com.example.contact_management_system;

import com.example.cms.ContactManagementSystemApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
		classes = ContactManagementSystemApplication.class,
		properties = {
				"spring.datasource.url=jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1",
				"spring.datasource.driver-class-name=org.h2.Driver",
				"spring.datasource.username=sa",
				"spring.datasource.password=",
				"spring.jpa.hibernate.ddl-auto=create-drop",
				"jwt.secret=test-only-secret-key-at-least-32-bytes-long",
				"jwt.expiration-ms=3600000"
		}
)
class ContactManagementSystemApplicationTests {

	@Test
	void contextLoads() {
	}
}
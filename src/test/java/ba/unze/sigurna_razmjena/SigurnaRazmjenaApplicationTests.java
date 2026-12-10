package ba.unze.sigurna_razmjena;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:context-test;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.task.scheduling.enabled=false",
		"app.data-init.enabled=false"
})
class SigurnaRazmjenaApplicationTests {

	@Test
	void contextLoads() {
	}

}

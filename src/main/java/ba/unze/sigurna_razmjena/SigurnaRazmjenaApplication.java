package ba.unze.sigurna_razmjena;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SigurnaRazmjenaApplication {

	public static void main(String[] args) {
		SpringApplication.run(SigurnaRazmjenaApplication.class, args);
	}

}

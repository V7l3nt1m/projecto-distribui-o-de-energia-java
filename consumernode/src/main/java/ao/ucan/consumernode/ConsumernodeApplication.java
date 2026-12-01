package ao.ucan.consumernode;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ConsumernodeApplication {

	public static void main(String[] args) {
		SpringApplication.run(ConsumernodeApplication.class, args);
	}

}

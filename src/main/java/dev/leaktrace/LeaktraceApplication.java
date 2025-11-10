package dev.leaktrace;

import dev.leaktrace.config.LeaktraceProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(LeaktraceProperties.class)
public class LeaktraceApplication {

	public static void main(String[] args) {
		SpringApplication.run(LeaktraceApplication.class, args);
	}

}
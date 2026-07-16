package de.fyltura.ancestryservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AncestryServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AncestryServiceApplication.class, args);
	}
	@Bean
	AncestryAnalyzer ancestryAnalyzer() {
		return new AncestryAnalyzer();
	}
}
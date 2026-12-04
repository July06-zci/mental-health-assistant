package com.itzw.assistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MentalHealthAssistantApplication {

	public static void main(String[] args) {
		SpringApplication.run(MentalHealthAssistantApplication.class, args);
	}

}

package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.EventBookingApplication;
import org.springframework.boot.SpringApplication;

public class TestEventBookingApplication {

	public static void main(String[] args) {
		SpringApplication.from(EventBookingApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

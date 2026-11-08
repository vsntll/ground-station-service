package dev.groundstation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GroundStationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(GroundStationServiceApplication.class, args);
	}

}

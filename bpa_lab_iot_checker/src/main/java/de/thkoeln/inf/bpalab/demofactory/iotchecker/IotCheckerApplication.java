package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Reads temperature readings from MongoDB and stores state changes as IoT events in MySQL and starts maintenance. */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class IotCheckerApplication {

    public static void main(String[] args) {
        SpringApplication.run(IotCheckerApplication.class, args);
    }
}

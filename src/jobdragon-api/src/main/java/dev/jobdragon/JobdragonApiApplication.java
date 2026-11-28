package dev.jobdragon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class JobdragonApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobdragonApiApplication.class, args);
    }
}

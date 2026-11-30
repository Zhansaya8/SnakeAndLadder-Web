package game;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


//Starts the Spring Boot web server on http://localhost:8080.

@SpringBootApplication
@EnableScheduling
public class SnakeAndLadderApplication {

    public static void main(String[] args) {
        SpringApplication.run(SnakeAndLadderApplication.class, args);
    }
}
package cl.duoc.levelup;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * API REST de Level-Up Gamer.
 * Capas: controller (HTTP) → service (reglas de negocio) → repository (JPA) → base de datos.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class LevelUpGamerApplication {

    public static void main(String[] args) {
        SpringApplication.run(LevelUpGamerApplication.class, args);
    }
}

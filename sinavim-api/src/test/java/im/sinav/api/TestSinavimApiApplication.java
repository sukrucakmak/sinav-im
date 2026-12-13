package im.sinav.api;

import org.springframework.boot.SpringApplication;

/**
 * Docker'sız yerel geliştirme: ./mvnw spring-boot:test-run
 * Veriler target/dev-pg klasöründe kalıcıdır.
 */
public class TestSinavimApiApplication {

    public static void main(String[] args) {
        if (System.getProperty("sinavim.dev.pg-data") == null) {
            System.setProperty("sinavim.dev.pg-data", "target/dev-pg");
        }
        SpringApplication.from(SinavimApiApplication::main).with(EmbeddedPostgresConfig.class).run(args);
    }
}

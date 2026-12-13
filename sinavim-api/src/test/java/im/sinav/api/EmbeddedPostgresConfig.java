package im.sinav.api;

import java.io.IOException;
import java.nio.file.Path;

import javax.sql.DataSource;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Docker olmadan gerçek bir PostgreSQL süreci başlatır (testler ve yerel geliştirme için).
 * sinavim.dev.pg-data sistem özelliği verilirse veri o klasörde kalıcı tutulur.
 */
@TestConfiguration(proxyBeanMethods = false)
public class EmbeddedPostgresConfig {

    @Bean(destroyMethod = "close")
    EmbeddedPostgres embeddedPostgres() throws IOException {
        EmbeddedPostgres.Builder builder = EmbeddedPostgres.builder();
        String dataDir = System.getProperty("sinavim.dev.pg-data");
        if (dataDir != null) {
            builder.setDataDirectory(Path.of(dataDir)).setCleanDataDirectory(false).setPort(54329);
        }
        return builder.start();
    }

    @Bean
    @Primary
    DataSource dataSource(EmbeddedPostgres pg) {
        return pg.getPostgresDatabase();
    }
}

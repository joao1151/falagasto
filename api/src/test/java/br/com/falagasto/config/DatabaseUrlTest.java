package br.com.falagasto.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;

class DatabaseUrlTest {

    @Test
    void translatesAProviderUrl() {
        assertThat(DatabaseUrl.toProperties(
                        "postgresql://app:p%40ss+1@ep-x.neon.tech/falagasto?sslmode=require&channel_binding=require"))
                .isEqualTo(Map.of(
                        "DB_URL", "jdbc:postgresql://ep-x.neon.tech/falagasto?sslmode=require",
                        "DB_USER", "app",
                        "DB_PASSWORD", "p@ss+1"));
    }

    @Test
    void isOptional() {
        assertThat(DatabaseUrl.toProperties(null)).isEmpty();
        assertThat(DatabaseUrl.toProperties(" ")).isEmpty();
    }

    @Test
    void refusesOtherFormatsWithoutPrintingThePassword() {
        for (String url : new String[] {"mysql://app:secret@host/db", "psql 'postgresql://app:secret@host/db'", "secret"}) {
            assertThatThrownBy(() -> DatabaseUrl.toProperties(url))
                    .hasMessageNotContaining("secret")
                    .hasNoCause();
        }
    }
}

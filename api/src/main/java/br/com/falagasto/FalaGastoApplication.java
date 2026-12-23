package br.com.falagasto;

import br.com.falagasto.config.DatabaseUrl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FalaGastoApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(FalaGastoApplication.class);
        app.setDefaultProperties(DatabaseUrl.toProperties(System.getenv("DATABASE_URL")));
        app.run(args);
    }
}

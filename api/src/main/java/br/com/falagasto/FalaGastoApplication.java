package br.com.falagasto;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FalaGastoApplication {

    public static void main(String[] args) {
        SpringApplication.run(FalaGastoApplication.class, args);
    }
}

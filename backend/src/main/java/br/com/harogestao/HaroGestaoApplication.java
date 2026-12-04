package br.com.harogestao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HaroGestaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(HaroGestaoApplication.class, args);
    }
}

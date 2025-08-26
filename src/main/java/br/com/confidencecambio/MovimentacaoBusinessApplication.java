package br.com.confidencecambio;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@OpenAPIDefinition
@EnableFeignClients
@EnableScheduling
@EnableConfigurationProperties({DynamoTablesProperties.class})
public class MovimentacaoBusinessApplication extends SpringBootServletInitializer {

    public static void main(final String[] args) {
        SpringApplication.run(MovimentacaoBusinessApplication.class, args);
    }

    @Override
    protected SpringApplicationBuilder configure(final SpringApplicationBuilder application) {
        return application.sources(MovimentacaoBusinessApplication.class);
    }
}

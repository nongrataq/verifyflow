package com.verifyflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI verifyFlowOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("VerifyFlow REST API")
                        .description("API платформы сдачи и проверки учебных работ")
                        .version("1.0.0")
                        .contact(new Contact().name("VerifyFlow").email("support@verifyflow.local"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")));
    }
}

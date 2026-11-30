package cl.duoc.fichasocial.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Configuracion de Swagger. Agrega el boton "Authorize" para pegar el JWT
// y probar los endpoints privados desde http://localhost:8080/swagger-ui.html
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fichaSocialOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Sistema de Ficha Social")
                        .version("1.0")
                        .description("""
                                API REST del Sistema de Ficha Social (DSY1104 Desarrollo Fullstack II, DuocUC).
                                Todos los datos son ficticios.

                                Para probar los endpoints privados: haz login en POST /api/v1/auth/login,
                                copia el accessToken y pégalo en el botón Authorize.

                                Usuarios de prueba: admin@fichasocial.cl / Admin1234,
                                funcionario@fichasocial.cl / Funcionario1234, ciudadano@fichasocial.cl / Ciudadano1234""")
                        .contact(new Contact().name("Equipo Ficha Social - DuocUC")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}

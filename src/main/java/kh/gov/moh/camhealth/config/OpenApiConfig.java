package kh.gov.moh.camhealth.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI camHealthHubOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CamHealth MoH Central Hub API")
                        .version("1.0.0")
                        .description("Bakong-style Hub-and-Spoke healthcare interoperability API connecting Cambodia Citizen Mobile App, Shared Hospital Web Portal, Dedicated Hospital Servers, CamDX Sandbox (MOI/MOH/MOP IDPoor/MLVT NSSF/Verify), and MEF DataEF Open APIs.")
                        .contact(new Contact().name("CamHealth Hackathon Team")))
                .components(new Components()
                        .addSecuritySchemes("HospitalId", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Hospital-Id")
                                .description("MoH Facility ID (e.g. FACILITY-0001 or FACILITY-0008)"))
                        .addSecuritySchemes("HospitalKey", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Hospital-Key")
                                .description("Hospital Spoke Key (e.g. CAMHEALTH-SPOKE-FAC-0001)")));
    }
}

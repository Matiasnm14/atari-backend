package upb.edu.atari;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Atari UPB", version = "0.0.1"))
@SecurityScheme(name = "crudBasic", type = SecuritySchemeType.HTTP, scheme = "basic")
public class AtariApplication {

	public static void main(String[] args) {
		SpringApplication.run(AtariApplication.class, args);
	}

}

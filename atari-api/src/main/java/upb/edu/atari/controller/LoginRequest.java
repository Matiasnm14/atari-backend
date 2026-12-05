package upb.edu.atari.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 40) String codigoUniversitario,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @Schema(format = "password")
        @NotBlank @Size(max = 128) String credencial
) {
    @Override
    public String toString() {
        return "LoginRequest";
    }
}

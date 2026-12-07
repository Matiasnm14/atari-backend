package upb.edu.atari.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SaludController {
    private final JdbcClient jdbc;

    SaludController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/salud")
    ResponseEntity<Void> salud() {
        try {
            jdbc.sql("select 1").query(Integer.class).single();
            return ResponseEntity.noContent().build();
        } catch (DataAccessException error) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }
}

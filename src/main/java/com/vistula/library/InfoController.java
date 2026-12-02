package com.vistula.library;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// GET /api/info -> information about the application
@RestController
public class InfoController {

    @GetMapping("/api/info")
    public Map<String, String> info() {
        return Map.of(
                "applicationName", "Library App",
                "studentId", "69082",
                "version", "1.0.0"
        );
    }
}

package com.ac.backend;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiStubController {
    @PostMapping("/debug")
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> debug() {
        return Map.of("code", "AI_DISABLED", "message", "AI debugging unavailable in demo");
    }
}

package com.example.backendLearning.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@Configuration
public class WebMvcConfig {

    @RestController
    static class FaviconController {
        @GetMapping("favicon.ico")
        @ResponseBody
        void returnNoFavicon() {
            // Empty 200 response to prevent 404 / 500 error logs when browsers request favicon
        }
    }
}

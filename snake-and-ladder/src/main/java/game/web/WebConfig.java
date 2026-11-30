package game.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @Configuration -> a class with settings that Spring reads at startup.
 *
 * CORS = permission for a web page from ANOTHER address to call this API.
 * If the frontend teammate opens their HTML from VS Code Live Server (http://127.0.0.1:5500)
 * or a Vite/React dev server (http://localhost:5173), the browser blocks calls to
 * http://localhost:8080 unless the server allows it here.
 * If the HTML files are put in src/main/resources/static, it is the same address and this is not needed.
 *
 * EXPANSION: before putting the game online, replace "*" with the real frontend address.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "DELETE")
                .allowedHeaders("*");
    }
}

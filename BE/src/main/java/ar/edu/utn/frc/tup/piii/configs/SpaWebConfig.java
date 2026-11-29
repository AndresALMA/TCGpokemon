package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.configs.ExcludeFromJacocoGeneratedReport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Sirve el frontend Angular (build estático) desde el mismo jar de Spring Boot.
 * Solo activo en el perfil {@code prod} para no afectar dev ni los tests.
 *
 * <p>Estrategia: el directorio configurado en {@code app.web-dir} se expone en {@code /**}.
 * Si el recurso pedido existe (assets JS/CSS/imágenes) se devuelve tal cual; si no existe
 * y no corresponde a ningún {@code @RequestMapping} (que tienen prioridad sobre este handler),
 * se devuelve {@code index.html} para que el router de Angular resuelva la ruta del lado del cliente.
 * Las rutas de API ({@code /games}, {@code /decks}, {@code /cards}, {@code /players},
 * {@code /dictionaries}) siguen siendo atendidas por sus controllers.
 */
@ExcludeFromJacocoGeneratedReport
@Configuration
@Profile("prod")
public class SpaWebConfig implements WebMvcConfigurer {

    @Value("${app.web-dir:classpath:/static/}")
    private String webDir;

    /**
     * La raíz ("/") la intercepta el WelcomePageHandlerMapping de Spring Boot, que con un
     * directorio estático externo falla (500). Mapearla explícitamente como view controller
     * tiene prioridad y hace forward a index.html, que el resource handler sí sirve.
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(webDir)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        // Sirve el asset solo si la ruta apunta a un archivo real existente.
                        // La raíz ("") y las rutas del router de Angular caen a index.html.
                        return (!resourcePath.isEmpty() && requested.exists() && requested.isReadable())
                                ? requested
                                : location.createRelative("index.html");
                    }
                });
    }
}

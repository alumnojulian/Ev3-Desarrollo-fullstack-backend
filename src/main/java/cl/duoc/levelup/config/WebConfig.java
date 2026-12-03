package cl.duoc.levelup.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

/**
 * ETag para el catálogo: si el navegador ya tiene la versión actual de productos o categorías,
 * el servidor responde 304 Not Modified sin volver a enviar el JSON (ahorra datos).
 */
@Configuration
public class WebConfig {

    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> etagCatalogo() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> registro = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        registro.addUrlPatterns("/api/v1/productos", "/api/v1/productos/*", "/api/v1/categorias");
        registro.setName("etagCatalogo");
        return registro;
    }
}

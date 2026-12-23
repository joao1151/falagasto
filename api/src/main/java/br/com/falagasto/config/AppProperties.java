package br.com.falagasto.config;

import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param zone            decides what "hoje" and "ontem" mean, whatever the server's clock says
 * @param allowedOrigins  frontends allowed to call the API
 * @param draftsPerMinute limit per IP on the endpoints that can cost model quota
 */
@ConfigurationProperties("app")
public record AppProperties(
        @DefaultValue("America/Sao_Paulo") ZoneId zone,
        @DefaultValue("http://localhost:5173") List<String> allowedOrigins,
        @DefaultValue("10") int draftsPerMinute) {}

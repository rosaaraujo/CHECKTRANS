package es.araujo.checktrans.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.apache.catalina.connector.Connector;
import org.apache.tomcat.util.net.SSLHostConfig;
import org.apache.tomcat.util.net.SSLHostConfigCertificate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LocalHttpsConfig {

    private static final Logger log = LoggerFactory.getLogger(LocalHttpsConfig.class);

    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> localHttps(ChecktransProperties properties) {
        return factory -> connector(properties.getHttps()).ifPresent(factory::addAdditionalTomcatConnectors);
    }

    static Optional<Connector> connector(ChecktransProperties.Https https) {
        if (!isFile(https.getCertificate()) || !isFile(https.getKey())) {
            return Optional.empty();
        }
        Connector connector = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
        connector.setPort(https.getPort());
        connector.setScheme("https");
        connector.setSecure(true);
        connector.setProperty("SSLEnabled", "true");

        SSLHostConfig host = new SSLHostConfig();
        SSLHostConfigCertificate certificate =
                new SSLHostConfigCertificate(host, SSLHostConfigCertificate.Type.UNDEFINED);
        certificate.setCertificateFile(Path.of(https.getCertificate()).toAbsolutePath().toString());
        certificate.setCertificateKeyFile(Path.of(https.getKey()).toAbsolutePath().toString());
        host.addCertificate(certificate);
        connector.addSslHostConfig(host);
        log.info("Local HTTPS enabled on port {}", https.getPort());
        return Optional.of(connector);
    }

    private static boolean isFile(String path) {
        return path != null && !path.isBlank() && Files.isRegularFile(Path.of(path))
                && Files.isReadable(Path.of(path));
    }
}

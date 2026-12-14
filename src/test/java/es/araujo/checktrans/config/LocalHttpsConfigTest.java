package es.araujo.checktrans.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.connector.Connector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalHttpsConfigTest {

    @Test
    void shouldStayOffWithoutTheCertificateFiles() {
        ChecktransProperties.Https https = new ChecktransProperties.Https();
        https.setCertificate("no-existe.crt");

        assertTrue(LocalHttpsConfig.connector(https).isEmpty());
    }

    @Test
    void shouldOpenASecureConnectorWhenBothFilesExist(@TempDir Path folder) throws IOException {
        ChecktransProperties.Https https = new ChecktransProperties.Https();
        https.setCertificate(Files.createFile(folder.resolve("local.crt")).toString());
        https.setKey(Files.createFile(folder.resolve("local.key")).toString());

        Connector connector = LocalHttpsConfig.connector(https).orElseThrow();

        assertEquals(8443, connector.getPort());
        assertTrue(connector.getSecure());
    }
}

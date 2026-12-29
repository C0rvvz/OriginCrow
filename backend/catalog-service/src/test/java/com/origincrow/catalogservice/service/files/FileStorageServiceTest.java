package com.origincrow.catalogservice.service.files;

import com.origincrow.catalogservice.exception.BusinessException;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path carpeta;

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    @Test
    @DisplayName("Guarda un PNG con nombre al azar y lo encuentra después")
    void guardaYUbicaUnaImagen() throws Exception {
        FileStorageService storage = new FileStorageService(carpeta.toString());

        FileStorageService.Guardado g = storage.guardar(new MockMultipartFile("archivo", "arte.svg", "image/svg+xml", PNG));

        assertThat(g.nombre()).matches("[a-f0-9]{32}\\.png");
        assertThat(g.tipo()).isEqualTo("image/png");
        assertThat(Files.readAllBytes(storage.ubicar(g.nombre()))).isEqualTo(PNG);
    }

    @Test
    @DisplayName("Rechaza lo que no es PNG, JPG o WEBP aunque diga ser imagen (por ejemplo un SVG)")
    void rechazaArchivosQueNoSonImagenes() {
        FileStorageService storage = new FileStorageService(carpeta.toString());
        byte[] svg = "<svg onload=alert(1)></svg>".getBytes();

        assertThatThrownBy(() -> storage.guardar(new MockMultipartFile("archivo", "x.png", "image/png", svg)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("PNG, JPG o WEBP");
        assertThatThrownBy(() -> storage.guardar(new MockMultipartFile("archivo", "x.png", "image/png", new byte[0])))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("No deja leer fuera de la carpeta ni nombres inventados")
    void noDejaSalirDeLaCarpeta() {
        FileStorageService storage = new FileStorageService(carpeta.toString());

        assertThatThrownBy(() -> storage.ubicar("../application.properties")).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> storage.ubicar("0123456789abcdef0123456789abcdef.png")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Reconoce JPG y WEBP por sus primeros bytes")
    void reconoceFormatos() {
        assertThat(FileStorageService.extensionReal(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0, 0, 0, 0, 0})).isEqualTo("jpg");
        assertThat(FileStorageService.extensionReal("RIFF0000WEBP".getBytes())).isEqualTo("webp");
        assertThat(FileStorageService.extensionReal("GIF89a000000".getBytes())).isNull();
    }
}

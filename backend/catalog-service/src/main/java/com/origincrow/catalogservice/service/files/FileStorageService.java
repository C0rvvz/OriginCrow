package com.origincrow.catalogservice.service.files;

import com.origincrow.catalogservice.exception.BusinessException;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Guarda las imágenes del estudio (arte subido, miniaturas y renders) en una carpeta del servidor.
 * En Docker esa carpeta es un volumen del disco del PC; más adelante se puede cambiar por la nube.
 * Solo acepta PNG, JPG y WEBP, revisando los primeros bytes del archivo (no la extensión).
 */
@Service
public class FileStorageService {

    public static final long MAXIMO_BYTES = 8L * 1024 * 1024;
    private static final Pattern NOMBRE_VALIDO = Pattern.compile("^[a-f0-9]{32}\\.(png|jpg|webp)$");
    private static final Map<String, String> TIPOS = Map.of("png", "image/png", "jpg", "image/jpeg", "webp", "image/webp");

    private final Path carpeta;

    public FileStorageService(@Value("${app.files.dir:./archivos}") String carpeta) {
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
    }

    public record Guardado(String nombre, String tipo, long bytes) {
    }

    public Guardado guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Elige una imagen");
        }
        if (archivo.getSize() > MAXIMO_BYTES) {
            throw new BusinessException("La imagen pesa más de 8 MB");
        }

        byte[] cabeza = new byte[12];
        try (InputStream in = archivo.getInputStream()) {
            int leidos = in.readNBytes(cabeza, 0, cabeza.length);
            if (leidos < 12) {
                throw new BusinessException("El archivo no es una imagen válida");
            }
        } catch (IOException e) {
            throw new BusinessException("No se pudo leer la imagen", e);
        }

        String extension = extensionReal(cabeza);
        if (extension == null) {
            throw new BusinessException("Solo se aceptan imágenes PNG, JPG o WEBP");
        }

        String nombre = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Files.createDirectories(carpeta);
            Path destino = carpeta.resolve(nombre);
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la imagen en el servidor", e);
        }
        return new Guardado(nombre, TIPOS.get(extension), archivo.getSize());
    }

    /** Ruta del archivo pedido; el nombre se valida para que no se pueda salir de la carpeta. */
    public Path ubicar(String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            throw new ResourceNotFoundException("Archivo no encontrado");
        }
        Path ruta = carpeta.resolve(nombre).normalize();
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw new ResourceNotFoundException("Archivo no encontrado");
        }
        return ruta;
    }

    public String tipoDe(String nombre) {
        return TIPOS.getOrDefault(nombre.substring(nombre.lastIndexOf('.') + 1), "application/octet-stream");
    }

    static String extensionReal(byte[] b) {
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        return null;
    }
}

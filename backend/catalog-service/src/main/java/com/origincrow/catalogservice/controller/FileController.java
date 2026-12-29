package com.origincrow.catalogservice.controller;

import com.origincrow.catalogservice.service.files.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

/** Imágenes del estudio guardadas en el servidor. Subir: personal de diseño. Ver: público (nombres al azar). */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService storage;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> subir(@RequestParam("archivo") MultipartFile archivo) {
        FileStorageService.Guardado g = storage.guardar(archivo);
        return ResponseEntity.ok(Map.of(
                "url", "/api/files/" + g.nombre(),
                "nombre", g.nombre(),
                "tipo", g.tipo(),
                "bytes", g.bytes()
        ));
    }

    @GetMapping("/{nombre}")
    public ResponseEntity<Resource> ver(@PathVariable String nombre) {
        Path ruta = storage.ubicar(nombre);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storage.tipoDe(nombre)))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'")
                .body(new FileSystemResource(ruta));
    }
}

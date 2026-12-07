package com.example.ms_protocolo.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlmacenamientoService {
    private final Path carpeta;

    public AlmacenamientoService(@Value("${app.fotos.carpeta}") String carpeta) {
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();

        try {
            Files.createDirectories(this.carpeta);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo crear la carpeta de las fotos: " + this.carpeta);
        }
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se recibio ninguna imagen");
        }
        if (!"image/jpeg".equals(archivo.getContentType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La foto debe ser JPG");
        }
        String nombre = UUID.randomUUID() + ".jpg";
        try {
            Files.copy(archivo.getInputStream(), carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la imagen");
        }
        return nombre;
    }

    public byte[] leer(String nombre) {
        try {
            return Files.readAllBytes(resolver(nombre));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La imagen no existe en el servidor");
        }
    }

    public void eliminar(String nombre) {
        if (nombre == null) {
            return;
        }
        try {
            Files.deleteIfExists(resolver(nombre));
        } catch (IOException | ResponseStatusException ignorada) {
        }
    }

    private Path resolver(String nombre) {
        Path archivo = carpeta.resolve(nombre).normalize();
        if (!archivo.startsWith(carpeta)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La imagen no existe en el servidor");
        }
        return archivo;
    }
}

package com.example.ms_protocolo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PutMapping;

import com.example.ms_protocolo.dto.AnularProtocolosRequestDTO;
import com.example.ms_protocolo.dto.CambiarEstadoRequestDTO;
import com.example.ms_protocolo.dto.ProtocoloRequestDTO;
import com.example.ms_protocolo.dto.ProtocoloResponseDTO;
import com.example.ms_protocolo.model.EnumEstado;
import com.example.ms_protocolo.service.ProtocoloService;
import org.springframework.web.bind.annotation.RequestBody;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/protocolos")
@RequiredArgsConstructor
public class ProtocoloController {

    private final ProtocoloService protocoloService;

    @PostMapping
    public ResponseEntity<ProtocoloResponseDTO> crear(@Valid @RequestBody ProtocoloRequestDTO request) {
        ProtocoloResponseDTO creado = protocoloService.guardar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping
    public ResponseEntity<List<ProtocoloResponseDTO>> listarTodos() {
        return ResponseEntity.ok(protocoloService.obtenerTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProtocoloResponseDTO> obtenerPorId(@PathVariable Long id) {
        return protocoloService.obtenerPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<ProtocoloResponseDTO>> buscarPorEstado(@PathVariable EnumEstado estado) {
        return ResponseEntity.ok(protocoloService.buscarPorEstado(estado));
    }

    @GetMapping("/estado/{estado}/count")
    public ResponseEntity<Long> contarPorEstado(@PathVariable EnumEstado estado) {
        return ResponseEntity.ok(protocoloService.contarPorEstado(estado));
    }

    @GetMapping("/resultados")
    public ResponseEntity<List<String>> listarResultados() {
        return ResponseEntity.ok(protocoloService.listarResultados());
    }

    @GetMapping("/tecnico/{idTecnico}")
    public ResponseEntity<List<ProtocoloResponseDTO>> buscarPorTecnico(@PathVariable Long idTecnico) {
        return ResponseEntity.ok(protocoloService.buscarPorTecnico(idTecnico));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<ProtocoloResponseDTO> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoRequestDTO request) {
        return protocoloService.cambiarEstado(id, request.getEstadoProtocolo())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/anular")
    public ResponseEntity<ProtocoloResponseDTO> anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularProtocolosRequestDTO request) {
        return ResponseEntity.ok(
                protocoloService.anularProtocolo(id, request.getMotivoAnulacion(), request.getIdUsuario()));
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProtocoloResponseDTO subirFoto(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return protocoloService.subirFoto(id, archivo);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> verFoto(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(protocoloService.obtenerFoto(id));
    }
}
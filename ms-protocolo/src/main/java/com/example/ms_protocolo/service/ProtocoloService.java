package com.example.ms_protocolo.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.example.ms_protocolo.client.InstrumentoClient;
import com.example.ms_protocolo.dto.ProtocoloRequestDTO;
import com.example.ms_protocolo.dto.ProtocoloResponseDTO;
import com.example.ms_protocolo.dto.VigenciaResponse;
import com.example.ms_protocolo.model.EnumEstado;
import com.example.ms_protocolo.model.EnumResultado;
import com.example.ms_protocolo.model.Protocolo;
import com.example.ms_protocolo.repository.ProtocoloRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProtocoloService {

    private final ProtocoloRepository protocoloRepository;
    private final InstrumentoClient instrumentoClient;
    private final AlmacenamientoService almacenamientoService;

    @Transactional
    public ProtocoloResponseDTO guardar(ProtocoloRequestDTO dto) {
        log.info("Creando protocolo con temperatura: {} y humedad: {}", dto.getTemperatura(), dto.getHumedad());

        if (dto.getIdInstrumento() != null) {
            VigenciaResponse vigencia = instrumentoClient.consultarVigencia(dto.getIdInstrumento());
            if (vigencia == null || !vigencia.isVigente()) {
                throw new RuntimeException(
                        "El instrumento tiene la calibracion vencida, no se puede registrar el protocolo");
            }
        }

        Protocolo protocolo = new Protocolo();
        protocolo.setFechaPrueba(dto.getFechaPrueba() != null ? dto.getFechaPrueba() : LocalDateTime.now());
        protocolo.setTemperatura(dto.getTemperatura());
        protocolo.setHumedad(dto.getHumedad());
        protocolo.setLatitud(dto.getLatitud());
        protocolo.setLongitud(dto.getLongitud());
        protocolo.setEstadoProtocolo(EnumEstado.PENDIENTE);
        protocolo.setResultadoPrueba(dto.getResultadoPrueba());
        protocolo.setIdTecnico(dto.getIdTecnico());
        protocolo.setIdInstrumento(dto.getIdInstrumento());

        Protocolo guardado = protocoloRepository.save(protocolo);

        log.info("Protocolo creado correctamente con id: {}", guardado.getIdProtocolo());

        return mapearAResponse(guardado);
    }

    public List<ProtocoloResponseDTO> obtenerTodos() {
        log.info("Listando todos los protocolos");

        List<ProtocoloResponseDTO> protocolos = protocoloRepository.findAll()
                .stream()
                .map(this::mapearAResponse)
                .collect(Collectors.toList());

        log.info("Total de protocolos encontrados: {}", protocolos.size());

        return protocolos;
    }

    public Optional<ProtocoloResponseDTO> obtenerPorId(Long id) {
        log.info("Buscando protocolo con id: {}", id);

        Optional<ProtocoloResponseDTO> protocolo = protocoloRepository.findById(id)
                .map(this::mapearAResponse);

        if (protocolo.isEmpty()) {
            log.warn("Protocolo no encontrado con id: {}", id);
        }
        return protocolo;
    }

    public List<ProtocoloResponseDTO> buscarPorEstado(EnumEstado estado) {
        log.info("Buscando protocolos por estado: {}", estado);

        List<ProtocoloResponseDTO> protocolos = protocoloRepository.buscarPorEstado(estado)
                .stream()
                .map(this::mapearAResponse)
                .collect(Collectors.toList());

        log.info("Total de protocolos encontrados con estado {}: {}", estado, protocolos.size());

        return protocolos;
    }

    public long contarPorEstado(EnumEstado estado) {
        log.info("Contando protocolos con estado: {}", estado);
        return protocoloRepository.contarPorEstado(estado);
    }

    public List<String> listarResultados() {
        return Arrays.stream(EnumResultado.values()).map(Enum::name).toList();
    }

    public List<ProtocoloResponseDTO> buscarPorTecnico(Long idTecnico) {
        log.info("Buscando protocolos del tecnico: {}", idTecnico);

        return protocoloRepository.findByIdTecnicoOrderByFechaPruebaDesc(idTecnico)
                .stream()
                .map(this::mapearAResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<ProtocoloResponseDTO> cambiarEstado(
            Long id, EnumEstado nuevoEstado) {
        log.info("Cambiando estado del protocolo {} a {}", id, nuevoEstado);

        return protocoloRepository.findById(id).map(protocolo -> {
            protocolo.setEstadoProtocolo(nuevoEstado);
            return mapearAResponse(protocoloRepository.save(protocolo));
        });
    }

    @Transactional
    public ProtocoloResponseDTO anularProtocolo(Long id, String motivo, Long idUsuario) {
        log.info("Anulando protocolo {} por usuario {}", id, idUsuario);

        Protocolo protocolo = protocoloRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Protocolo no encontrado"));

        if (motivo == null || motivo.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El motivo de anulacion es obligatorio");
        }

        if (protocolo.getEstadoProtocolo() == EnumEstado.FORMALIZADO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Un protocolo formalizado no se puede anular");
        }

        if (protocolo.getEstadoProtocolo() == EnumEstado.ANULADO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "El protocolo ya esta anulado");
        }

        protocolo.setEstadoProtocolo(EnumEstado.ANULADO);
        protocolo.setMotivoAnulado(motivo.trim());
        protocolo.setFechaAnulacion(LocalDateTime.now());
        protocolo.setAnuladoPor(idUsuario);

        return mapearAResponse(protocoloRepository.save(protocolo));
    }

    @Transactional
    public ProtocoloResponseDTO subirFoto(Long id, MultipartFile archivo) {
        Protocolo protocolo = protocoloRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Protocolo no encontrado"));

        String anterior = protocolo.getFotoUrl();
        String nueva = almacenamientoService.guardar(archivo);
        protocolo.setFotoUrl(nueva);

        Protocolo guardado;
        try {
            guardado = protocoloRepository.save(protocolo);
        } catch (RuntimeException e) {
            almacenamientoService.eliminar(nueva);
            throw e;
        }

        almacenamientoService.eliminar(anterior);
        return mapearAResponse(guardado);
    }

    public byte[] obtenerFoto(Long id) {
        Protocolo protocolo = protocoloRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Protocolo no encontrado"));
        if (protocolo.getFotoUrl() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La foto del protocolo no existe");
        }
        return almacenamientoService.leer(protocolo.getFotoUrl());
    }

    private String urlFoto(Protocolo protocolo) {
        if (protocolo.getFotoUrl() == null) {
            return null;
        }
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/protocolos/" + protocolo.getIdProtocolo() + "/foto")
                .queryParam("v", protocolo.getFotoUrl())
                .toUriString();
    }

    private ProtocoloResponseDTO mapearAResponse(Protocolo protocolo) {
        return new ProtocoloResponseDTO(
                protocolo.getIdProtocolo(),
                protocolo.getFechaPrueba(),
                protocolo.getTemperatura(),
                protocolo.getHumedad(),
                protocolo.getLatitud(),
                protocolo.getLongitud(),
                protocolo.getEstadoProtocolo(),
                protocolo.getResultadoPrueba(),
                protocolo.getIdTecnico(),
                protocolo.getIdInstrumento(),
                protocolo.getMotivoAnulado(),
                protocolo.getFechaAnulacion(),
                urlFoto(protocolo));
    }
}

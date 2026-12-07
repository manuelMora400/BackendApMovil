package com.example.ms_protocolo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AnularProtocolosRequestDTO {

    @NotBlank(message = "El motivo de anulacion es obligatorio")
    @Size(min = 10, max = 200, message = "El mensaje debe contener entre 10 a 200 caracteres")
    private String motivoAnulacion;

    @NotNull(message = "El usuario es obligatorio")
    private Long idUsuario;

}

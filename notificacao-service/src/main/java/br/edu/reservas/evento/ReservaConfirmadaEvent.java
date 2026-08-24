package br.edu.reservas.evento;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReservaConfirmadaEvent {

    private Long reservaId;
    private String clienteNome;
    private String clienteEmail;
    private String status;
    private Integer mesaNumero;
    private String mensagem;
}
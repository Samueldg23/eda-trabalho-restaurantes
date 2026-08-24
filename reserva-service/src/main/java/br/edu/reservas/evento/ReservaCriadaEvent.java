package br.edu.reservas.evento;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReservaCriadaEvent {

    private Long reservaId;
    private String clienteNome;
    private String clienteEmail;
    private Integer quantidadePessoas;
    private String dataHora;
}
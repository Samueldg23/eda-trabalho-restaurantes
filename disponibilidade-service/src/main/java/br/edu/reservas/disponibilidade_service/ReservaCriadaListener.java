package br.edu.reservas.disponibilidade_service;

import br.edu.reservas.evento.ReservaCriadaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservaCriadaListener {

    private final DisponibilidadeService disponibilidadeService;

    @RabbitListener(queues = RabbitMQConfig.FILA_DISPONIBILIDADE)
    public void receber(ReservaCriadaEvent evento) {

        log.info("EVENTO RECEBIDO -> reservaId={} cliente={} pessoas={}",
                evento.getReservaId(), evento.getClienteNome(), evento.getQuantidadePessoas());

        if (evento.getReservaId() == null || evento.getQuantidadePessoas() == null) {
            log.warn("Evento incompleto - ignorado");
            return;
        }

        disponibilidadeService.analisar(evento);
    }
}
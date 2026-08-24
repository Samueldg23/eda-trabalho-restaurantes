package br.edu.reservas.reserva_service;

import br.edu.reservas.evento.ReservaConfirmadaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StatusListener {

    private final ReservaRepository reservaRepository;

    @RabbitListener(queues = RabbitMQConfig.FILA_STATUS)
    public void receber(ReservaConfirmadaEvent evento) {

        log.info("EVENTO RECEBIDO -> reservaId={} status={} mesa={}",
                evento.getReservaId(), evento.getStatus(), evento.getMesaNumero());

        Reserva reserva = reservaRepository.findById(evento.getReservaId()).orElse(null);
        if (reserva == null) {
            log.warn("Reserva {} nao encontrada - evento ignorado", evento.getReservaId());
            return;
        }

        reserva.setStatus(evento.getStatus());
        reserva.setMesaNumero(evento.getMesaNumero());
        reservaRepository.save(reserva);

        log.info("Banco atualizado -> reserva {} agora esta {}",
                reserva.getId(), reserva.getStatus());
    }
}
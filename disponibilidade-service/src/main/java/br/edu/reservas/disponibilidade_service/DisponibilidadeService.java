package br.edu.reservas.disponibilidade_service;

import br.edu.reservas.evento.ReservaConfirmadaEvent;
import br.edu.reservas.evento.ReservaCriadaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class DisponibilidadeService {

    private final MesaRepository mesaRepository;
    private final RabbitTemplate rabbitTemplate;

    public void analisar(ReservaCriadaEvent evento) {

        Mesa escolhida = null;
        for (Mesa mesa : mesaRepository.findByOcupadaFalseOrderByCapacidadeAsc()) {
            if (mesa.getCapacidade() >= evento.getQuantidadePessoas()) {
                escolhida = mesa;
                break;
            }
        }

        ReservaConfirmadaEvent resposta;

        if (escolhida == null) {
            String mensagem = "Nao ha mesa livre para " + evento.getQuantidadePessoas() + " pessoas";
            log.warn("RESERVA RECUSADA -> {}", mensagem);

            resposta = new ReservaConfirmadaEvent(
                    evento.getReservaId(),
                    evento.getClienteNome(),
                    evento.getClienteEmail(),
                    "RECUSADA",
                    null,
                    mensagem);
        } else {
            escolhida.setOcupada(true);
            escolhida.setReservaId(evento.getReservaId());
            mesaRepository.save(escolhida);

            String mensagem = "Mesa " + escolhida.getNumero() + " reservada ("
                    + escolhida.getCapacidade() + " lugares)";
            log.info("RESERVA CONFIRMADA -> {}", mensagem);

            resposta = new ReservaConfirmadaEvent(
                    evento.getReservaId(),
                    evento.getClienteNome(),
                    evento.getClienteEmail(),
                    "CONFIRMADA",
                    escolhida.getNumero(),
                    mensagem);
        }

        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_FANOUT, "", resposta);
        log.info("EVENTO PUBLICADO -> exchange={} (fanout, vai para todas as filas ligadas)",
                RabbitMQConfig.EXCHANGE_FANOUT);
    }
}
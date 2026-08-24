package br.edu.reservas.reserva_service;

import br.edu.reservas.evento.ReservaCriadaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final RabbitTemplate rabbitTemplate;

    public Reserva criar(Reserva reserva) {

        if (reserva.getClienteNome() == null || reserva.getClienteNome().isBlank()) {
            throw new IllegalArgumentException("O nome do cliente e obrigatorio");
        }
        if (reserva.getQuantidadePessoas() == null || reserva.getQuantidadePessoas() < 1) {
            throw new IllegalArgumentException("A quantidade de pessoas deve ser no minimo 1");
        }

        reserva.setStatus("PENDENTE");
        reserva.setMesaNumero(null);
        Reserva salva = reservaRepository.save(reserva);

        log.info("Reserva salva no banco -> id={} cliente={} pessoas={}",
                salva.getId(), salva.getClienteNome(), salva.getQuantidadePessoas());

        ReservaCriadaEvent evento = new ReservaCriadaEvent(
                salva.getId(),
                salva.getClienteNome(),
                salva.getClienteEmail(),
                salva.getQuantidadePessoas(),
                salva.getDataHora());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_TOPIC,
                RabbitMQConfig.ROUTING_KEY_CRIADA,
                evento);

        log.info("EVENTO PUBLICADO -> exchange={} routingKey={} reservaId={}",
                RabbitMQConfig.EXCHANGE_TOPIC, RabbitMQConfig.ROUTING_KEY_CRIADA, salva.getId());

        return salva;
    }

    public List<Reserva> listar() {
        return reservaRepository.findAll();
    }
}
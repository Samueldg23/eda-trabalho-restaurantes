package br.edu.reservas.notificacao_service;

import br.edu.reservas.evento.ReservaConfirmadaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificacaoListener {

    private final NotificacaoRepository notificacaoRepository;

    @RabbitListener(queues = RabbitMQConfig.FILA_NOTIFICACAO)
    public void receber(ReservaConfirmadaEvent evento) {

        log.info("EVENTO RECEBIDO -> reservaId={} status={}",
                evento.getReservaId(), evento.getStatus());

        if (evento.getClienteEmail() == null) {
            log.warn("Evento sem e-mail do cliente - ignorado");
            return;
        }

        String canal = "CONFIRMADA".equals(evento.getStatus()) ? "EMAIL" : "SMS";
        String texto = "Ola " + evento.getClienteNome() + ", sua reserva esta "
                + evento.getStatus() + ". " + evento.getMensagem();

        log.info("--------------------------------------------------");
        log.info("[{}] para {}", canal, evento.getClienteEmail());
        log.info("{}", texto);
        log.info("--------------------------------------------------");

        Notificacao notificacao = new Notificacao();
        notificacao.setReservaId(evento.getReservaId());
        notificacao.setDestinatario(evento.getClienteEmail());
        notificacao.setCanal(canal);
        notificacao.setMensagem(texto);
        notificacao.setEnviadaEm(LocalDateTime.now().toString());
        notificacaoRepository.save(notificacao);

        log.info("Notificacao salva no banco");
    }
}
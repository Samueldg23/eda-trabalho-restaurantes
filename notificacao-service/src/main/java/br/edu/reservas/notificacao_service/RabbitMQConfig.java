package br.edu.reservas.notificacao_service;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_FANOUT = "reservas.fanout";
    public static final String FILA_NOTIFICACAO = "notificacao.queue";

    @Bean
    public FanoutExchange reservasFanout() {
        return new FanoutExchange(EXCHANGE_FANOUT);
    }

    @Bean
    public Queue filaNotificacao() {
        return new Queue(FILA_NOTIFICACAO, true);
    }

    @Bean
    public Binding bindingNotificacao() {
        return BindingBuilder.bind(filaNotificacao()).to(reservasFanout());
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter("br.edu.reservas.*");
    }
}
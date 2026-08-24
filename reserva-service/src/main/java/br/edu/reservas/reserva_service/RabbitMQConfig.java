package br.edu.reservas.reserva_service;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_TOPIC = "reservas.topic";
    public static final String EXCHANGE_FANOUT = "reservas.fanout";
    public static final String ROUTING_KEY_CRIADA = "reserva.criada";
    public static final String FILA_STATUS = "reserva.status.queue";

    @Bean
    public TopicExchange reservasTopic() {
        return new TopicExchange(EXCHANGE_TOPIC);
    }

    @Bean
    public FanoutExchange reservasFanout() {
        return new FanoutExchange(EXCHANGE_FANOUT);
    }

    @Bean
    public Queue filaStatus() {
        return new Queue(FILA_STATUS, true);
    }

    @Bean
    public Binding bindingStatus() {
        return BindingBuilder.bind(filaStatus()).to(reservasFanout());
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter("br.edu.reservas.*");
    }
}
package br.edu.reservas.disponibilidade_service;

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
    public static final String FILA_DISPONIBILIDADE = "disponibilidade.queue";
    public static final String BINDING_KEY = "reserva.*";

    @Bean
    public TopicExchange reservasTopic() {
        return new TopicExchange(EXCHANGE_TOPIC);
    }

    @Bean
    public FanoutExchange reservasFanout() {
        return new FanoutExchange(EXCHANGE_FANOUT);
    }

    @Bean
    public Queue filaDisponibilidade() {
        return new Queue(FILA_DISPONIBILIDADE, true);
    }

    @Bean
    public Binding bindingDisponibilidade() {
        return BindingBuilder.bind(filaDisponibilidade())
                .to(reservasTopic())
                .with(BINDING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter("br.edu.reservas.*");
    }
}
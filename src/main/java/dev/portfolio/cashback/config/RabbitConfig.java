package dev.portfolio.cashback.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "cashback.events";
    public static final String QUEUE = "cashback.notifications";
    public static final String ROUTING_KEY = "cashback.earned";

    @Bean
    DirectExchange cashbackExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue cashbackNotificationQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    Binding cashbackBinding(Queue cashbackNotificationQueue, DirectExchange cashbackExchange) {
        return BindingBuilder.bind(cashbackNotificationQueue).to(cashbackExchange).with(ROUTING_KEY);
    }
}

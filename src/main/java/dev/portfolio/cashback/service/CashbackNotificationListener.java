package dev.portfolio.cashback.service;

import dev.portfolio.cashback.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CashbackNotificationListener {
    private static final Logger log = LoggerFactory.getLogger(CashbackNotificationListener.class);

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onCashbackEarned(String payload) {
        // Nesta demo a notificação fica no log; não há envio de SMS, e-mail ou dinheiro.
        log.info("Notificação demonstrativa de cashback recebida: {}", payload);
    }
}

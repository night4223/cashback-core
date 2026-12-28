package dev.portfolio.cashback.service;

import dev.portfolio.cashback.config.RabbitConfig;
import dev.portfolio.cashback.repository.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(OutboxRepository outboxRepository, RabbitTemplate rabbitTemplate) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay-ms:3000}")
    @Transactional
    public void publishPending() {
        var pending = outboxRepository.findTop50ByPublishedAtIsNullOrderByOccurredAtAsc();
        for (var event : pending) {
            try {
                rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, event.getRoutingKey(), event.getPayload());
                event.markPublished();
            } catch (RuntimeException ex) {
                // Mantém o evento pendente para uma nova tentativa no próximo ciclo.
                log.warn("Falha ao publicar evento de outbox {}. Será tentado novamente.", event.getId(), ex);
                break;
            }
        }
    }
}

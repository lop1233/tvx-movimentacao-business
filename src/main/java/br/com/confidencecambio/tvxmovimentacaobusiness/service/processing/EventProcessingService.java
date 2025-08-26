package br.com.confidencecambio.tvxmovimentacaobusiness.service.processing;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.WebhookCallbackProcessingException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentParticipant;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.TaxIdentifier;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.ExternalEventsService;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.TransactionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

import java.math.BigDecimal;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@Slf4j
public class EventProcessingService {

    private static final int ACCOUNT_PARTS_EXPECTED = 2;

    private static final Pattern NON_ALNUM_SPLIT =
            Pattern.compile("[^\\p{Alnum}]+", Pattern.UNICODE_CHARACTER_CLASS);

    private final ObjectMapper objectMapper;
    private final WebhookRawEventService webhookRawEventService;
    private final ExternalEventsService externalEventService;
    private final TransactionService transactionService;

    public EventProcessingService(final ObjectMapper objectMapper,
                                  final WebhookRawEventService webhookRawEventService,
                                  final ExternalEventsService externalEventService,
                                  final TransactionService transactionService) {
        this.objectMapper = objectMapper.copy();
        this.webhookRawEventService = Objects.requireNonNull(webhookRawEventService,
                "WebhookRawEventService cannot be null");
        this.externalEventService = Objects.requireNonNull(externalEventService,
                "ExternalEventsService cannot be null");
        this.transactionService = Objects.requireNonNull(transactionService,
                "TransactionService cannot be null");
    }

    public void processWebhookCashIn(final MateraCallback callback) {
        Optional.ofNullable(callback).ifPresentOrElse(this::executionProcess,
                () -> log.warn("Callback recebido é nulo. Ignorando processamento."));
    }

    private void executionProcess(final MateraCallback validCallback) {
        final String transactionId = Optional.ofNullable(validCallback.getTransactionId()).orElse("N/A");

        try {
            persistRawEvent(validCallback, transactionId);
        } catch (JsonProcessingException | DynamoDbException ex) {
            log.error("Erro ao persistir evento webhook completo. transactionId={}, erro={}", transactionId,
                    ex.getMessage(), ex);
            throw new WebhookCallbackProcessingException("Erro ao salvar evento webhook completo: " +
                    transactionId, ex);
        }

        final String documentoRemetente = extractDocumentoRemetente(validCallback);
        final String accountId = Optional.ofNullable(validCallback.getRecipientAccount())
                .map(ExternalEvents.RecipientAccount::getAccountId)
                .orElse(null);

        final Optional<AccountIds> maybeIds = parseAccountIds(accountId);

        if ("N/A".equals(transactionId) || isDocumentoInvalido(documentoRemetente) || maybeIds.isEmpty()) {
            log.warn("Callback inválido. Campos obrigatórios ausentes. transactionId={}, documento={}, accountId={}",
                    transactionId, documentoRemetente, accountId);
            return;
        }

        final AccountIds ids = maybeIds.get();
        final String managementAccountId = ids.managementAccountId();
        final String poolAccountId = ids.poolAccountId();

        final String tipoEvento = validCallback.getCallbackType();
        final String externalId = Optional.ofNullable(validCallback.getExternalIdentifier()).orElse("N/A");
        final BigDecimal value = Optional.ofNullable(validCallback.getReceivedAmount()).orElse(BigDecimal.ZERO);

        log.info("Iniciando processamento do webhook: tipo={}, documento={}, transacao={}, externalId={}, value={}," +
                        " managementAccountId={}, poolAccountId={}",
                tipoEvento, documentoRemetente, transactionId, externalId, value, managementAccountId, poolAccountId);

        try {
            ExternalEvents externalEvent = buildExternalEvent(validCallback, externalId, transactionId, tipoEvento);
            externalEventService.save(externalEvent);
            log.info("Evento salvo com sucesso na tabela ExternalEvents. externalIdentifier={}", externalId);

            Transaction transaction = Transaction.fromMateraCallback(validCallback, transactionId, externalId,
                    managementAccountId, value);
            transactionService.save(transaction);
            log.info("Transação registrada com sucesso na tabela Transaction. transactionId={}, value={}",
                    transactionId, value);

        } catch (DynamoDbException ex) {
            log.error("Erro ao processar o callback. transactionId={}, erro={}", transactionId, ex.getMessage(), ex);
            throw new WebhookCallbackProcessingException("Erro inesperado ao processar o callback: " +
                    transactionId, ex);
        }
    }

    private void persistRawEvent(final MateraCallback validCallback, final String transactionId)
            throws JsonProcessingException, DynamoDbException {
        String rawJson = objectMapper.writeValueAsString(validCallback);
        webhookRawEventService.saveRaw(transactionId, validCallback.getCallbackType(), rawJson);
    }

    private static String extractDocumentoRemetente(final MateraCallback validCallback) {
        return Optional.ofNullable(validCallback.getInstantPayment())
                .map(InstantPaymentTransaction::getSender)
                .map(InstantPaymentParticipant::getTaxIdentifier)
                .map(TaxIdentifier::getTaxId)
                .orElse(null);
    }

    private static boolean isDocumentoInvalido(final String documentoRemetente) {
        return documentoRemetente == null || documentoRemetente.isBlank();
    }

    private static ExternalEvents buildExternalEvent(final MateraCallback validCallback, final String externalId,
                                                     final String transactionId, final String tipoEvento) {
        return ExternalEvents.builder()
                .externalIdentifier(externalId)
                .transactionId(transactionId)
                .callbackType(tipoEvento)
                .mediator(validCallback.getMediator())
                .version(validCallback.getVersion())
                .recipientAccount(validCallback.getRecipientAccount())
                .instantPayment(validCallback.getInstantPayment())
                .financialStatement(Map.of("status", validCallback.getStatus()))
                .build();
    }

    // ===== Helpers =====

    private static Optional<AccountIds> parseAccountIds(final String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return Optional.empty();
        }

        final List<String> parts = NON_ALNUM_SPLIT
                .splitAsStream(accountId)
                .filter(part -> !part.isBlank())
                .toList();

        return switch (parts.size()) {
            case ACCOUNT_PARTS_EXPECTED -> toAccountIds(parts);
            default -> Optional.empty();
        };
    }

    private static Optional<AccountIds> toAccountIds(final List<String> parts) {
        final Iterator<String> it = parts.iterator();
        final String management = it.next();
        final String pool = it.next();
        return Optional.of(new AccountIds(management, pool));
    }



    private record AccountIds(String managementAccountId, String poolAccountId) { }
}

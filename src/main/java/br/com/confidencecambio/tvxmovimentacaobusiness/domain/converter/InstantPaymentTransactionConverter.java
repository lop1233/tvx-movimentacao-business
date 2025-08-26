package br.com.confidencecambio.tvxmovimentacaobusiness.domain.converter;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * Converter para serializar e desserializar InstantPaymentTransaction no DynamoDB.
 */
public class InstantPaymentTransactionConverter implements AttributeConverter<InstantPaymentTransaction> {

    private static final Logger LOGGER = LoggerFactory.getLogger(InstantPaymentTransactionConverter.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public AttributeValue transformFrom(final InstantPaymentTransaction input) {
        if (input == null) {
            return null;
        }
        final String json = OBJECT_MAPPER.valueToTree(input).toString();
        return AttributeValue.builder().s(json).build();
    }

    @Override
    public InstantPaymentTransaction transformTo(final AttributeValue input) {
        if (input == null || input.s() == null || input.s().isBlank()) {
            return null;
        }
        final String json = input.s();
        try {
            return OBJECT_MAPPER.readValue(json, InstantPaymentTransaction.class);
        } catch (JsonProcessingException e) {
            LOGGER.warn(
                    "Falha ao desserializar InstantPaymentTransaction a partir do JSON armazenado: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public EnhancedType<InstantPaymentTransaction> type() {
        return EnhancedType.of(InstantPaymentTransaction.class);
    }

    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.S;
    }
}

package br.com.confidencecambio.tvxmovimentacaobusiness.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(staticName = "of")
public class ValidationResult {
    private final boolean valid;
    private final String message;
    private final String tipo;
    private final String documento;
    private final String managementAccountId;
    private final String poolAccountId;

    public static ValidationResult invalid(final String message) {
        return new ValidationResult(false, message, null, null, null, null);
    }

    public static ValidationResult valid(final String tipo, final String documento,
                                         final String managementAccountId, final String poolAccountId) {
        return new ValidationResult(true, null, tipo, documento, managementAccountId, poolAccountId);
    }

    public static ValidationResult validTipo(final String tipo) {
        return new ValidationResult(true, null, tipo, null, null, null);
    }

    public static ValidationResult validTipoDocumento(final String tipo, final String documento) {
        return new ValidationResult(true, null, tipo, documento, null, null);
    }

    public static ValidationResult validTipoDocumentoManagementAccount(final String tipo,
                                                                       final String documento,
                                                                       final String managementAccountId) {
        return new ValidationResult(true, null, tipo, documento, managementAccountId, null);
    }
}

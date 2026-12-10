package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.XpTransaction;
import java.time.OffsetDateTime;
public record XpTransactionResponse(Long id, Integer amount, String reason, OffsetDateTime createdAt) {
    public static XpTransactionResponse from(XpTransaction transaction) {
        return new XpTransactionResponse(transaction.getId(), transaction.getAmount(), transaction.getReason(), transaction.getCreatedAt());
    }
}

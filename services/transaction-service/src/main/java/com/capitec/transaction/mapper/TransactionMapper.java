package com.capitec.transaction.mapper;

import com.capitec.transaction.dto.TransactionResponse;
import com.capitec.transaction.model.TransactionEntity;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionResponse toResponse(TransactionEntity entity) {
        return new TransactionResponse(
                entity.getId(),
                entity.getAccountId(),
                entity.getCustomerId(),
                entity.getReferenceNumber(),
                entity.getMerchantName(),
                entity.getMerchantCategory(),
                entity.getMerchantCategory().getLabel(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getStatus(),
                entity.getStatus().getLabel(),
                entity.getTransactionTimestamp()
        );
    }
}

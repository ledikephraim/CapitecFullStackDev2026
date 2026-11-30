package com.capitec.transaction.mapper;

import com.capitec.transaction.dto.AccountResponse;
import com.capitec.transaction.model.AccountEntity;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {

    public AccountResponse toResponse(AccountEntity entity) {
        return new AccountResponse(
                entity.getId(),
                entity.getAccountNumber(),
                entity.getAccountType(),
                entity.getAccountType().getLabel(),
                entity.getCurrency(),
                entity.getCurrentBalance(),
                entity.getCreatedAt()
        );
    }
}

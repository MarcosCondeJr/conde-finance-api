package com.marcoscondejr.conde_finance_api.exception;

import org.springframework.security.authentication.AccountStatusException;

public class UserNotActiveException extends AccountStatusException {
    public UserNotActiveException(String message) {
        super(message);
    }
}

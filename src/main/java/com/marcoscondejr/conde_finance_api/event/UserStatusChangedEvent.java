package com.marcoscondejr.conde_finance_api.event;

import com.marcoscondejr.conde_finance_api.enums.UserStatus;

public record UserStatusChangedEvent(
        Long userId,
        UserStatus from,
        UserStatus to
) {
}

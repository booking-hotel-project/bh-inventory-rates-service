package ru.booking.hotel.domain.rate;

import java.math.BigDecimal;
import java.util.UUID;

public record RatePlanCancellationPolicy(
        UUID ratePlanId,
        boolean refundable,
        String cancellationPolicy,
        int freeCancellationHours,
        BigDecimal lateCancellationFeePct
) {
}

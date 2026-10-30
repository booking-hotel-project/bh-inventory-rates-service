package ru.booking.hotel.domain.rate;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RatePlan {

    UUID id;
    UUID roomTypeId;
    String name;
    BigDecimal basePrice;
    BigDecimal seasonalMarkupPct;
    BigDecimal discountPct;
    String cancellationPolicy;
    Boolean refundable;

}

package ru.booking.hotel.domain.rate;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import lombok.*;
import lombok.experimental.FieldDefaults;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(of = {"ratePlanId", "date"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PriceDay implements Serializable {

    private static final long serialVersionUID = 1L;

    UUID ratePlanId;
    LocalDate date;
    BigDecimal price;
    String currency;

}

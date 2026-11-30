package ch.dboeckli.guru.jpa.rest.ui;

import ch.dboeckli.guru.jpa.rest.domain.BeerStyleEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BeerForm {

    private UUID id;

    private String beerName;

    private BeerStyleEnum beerStyle;

    private String upc;

    private Integer quantityOnHand;

    private BigDecimal price;

}

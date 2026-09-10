package com.example.travelagent.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CoreBudgetCalculatorTest {

    private final CoreBudgetCalculator calculator = new CoreBudgetCalculator();

    @Test
    void onlyAddsRoundTripTransportAndAccommodation() {
        var result = calculator.calculate(new BigDecimal("300"), new BigDecimal("280"),
                2, new BigDecimal("450"), 2, 1);

        assertThat(result.outboundTransport()).isEqualByComparingTo("600.00");
        assertThat(result.returnTransport()).isEqualByComparingTo("560.00");
        assertThat(result.accommodation()).isEqualByComparingTo("900.00");
        assertThat(result.total()).isEqualByComparingTo("2060.00");
        assertThat(result.excludedCosts()).contains("餐饮", "景点门票", "市内交通");
    }

    @Test
    void rejectsInvalidQuantities() {
        assertThatIllegalArgumentException().isThrownBy(() -> calculator.calculate(
                BigDecimal.ONE, BigDecimal.ONE, 0, BigDecimal.ONE, 2, 1));
    }
}

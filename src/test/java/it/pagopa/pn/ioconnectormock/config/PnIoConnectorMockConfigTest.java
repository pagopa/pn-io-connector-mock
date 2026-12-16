package it.pagopa.pn.ioconnectormock.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PnIoConnectorMockConfigTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeFactory() {
        factory.close();
    }

    @Test
    void paymentsDataMaxItems_belowOne_violation() {
        PnIoConnectorMockConfig config = new PnIoConnectorMockConfig();
        config.setPaymentsDataMaxItems(0);

        assertThat(validator.validate(config))
                .anyMatch(violation -> "paymentsDataMaxItems".equals(violation.getPropertyPath().toString()));
    }

    @Test
    void paymentsDataMaxItems_null_violation() {
        PnIoConnectorMockConfig config = new PnIoConnectorMockConfig();

        assertThat(validator.validate(config))
                .anyMatch(violation -> "paymentsDataMaxItems".equals(violation.getPropertyPath().toString()));
    }

    @Test
    void paymentsDataMaxItems_one_noViolation() {
        PnIoConnectorMockConfig config = new PnIoConnectorMockConfig();
        config.setPaymentsDataMaxItems(1);

        assertThat(validator.validate(config)).isEmpty();
    }
}

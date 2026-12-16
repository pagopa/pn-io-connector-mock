package it.pagopa.pn.ioconnectormock.service;

import it.pagopa.pn.ioconnectormock.config.PnIoConnectorMockConfig;
import it.pagopa.pn.ioconnectormock.exception.PaymentsDataValidationException;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.MessageContent;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.Payee;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.PaymentData;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.PaymentsDataItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentsDataValidatorTest {

    private static final String NOTICE_1 = "265852349589452273";
    private static final String NOTICE_2 = "265852349589452281";
    private static final String FISCAL_CODE_1 = "38291048166";
    private static final String FISCAL_CODE_2 = "12345678901";

    private PaymentsDataValidator validator;

    @BeforeEach
    void setUp() {
        PnIoConnectorMockConfig config = new PnIoConnectorMockConfig();
        config.setPaymentsDataMaxItems(3);
        validator = new PaymentsDataValidator(config);
    }

    @Test
    void validate_threeItemsWithMaxThree_accepted() {
        MessageContent content = content().paymentsData(distinctItems(3));

        assertThatCode(() -> validator.validate(content)).doesNotThrowAnyException();
    }

    @Test
    void validate_fourItemsWithMaxThree_rejected() {
        MessageContent content = content().paymentsData(distinctItems(4));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_paymentDataAndPaymentsData_rejected() {
        MessageContent content = content()
                .paymentData(new PaymentData(12000L, NOTICE_1))
                .paymentsData(distinctItems(2));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_sameNoticeWithoutPayee_rejected() {
        MessageContent content = content().paymentsData(List.of(item(NOTICE_1, 12000L, null), item(NOTICE_1, 12000L, null)));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_sameNoticeSamePayee_rejected() {
        MessageContent content = content().paymentsData(List.of(
                item(NOTICE_1, 12000L, FISCAL_CODE_1), item(NOTICE_1, 12000L, FISCAL_CODE_1)));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_sameNoticeSamePayeeDifferentAmounts_rejected() {
        MessageContent content = content().paymentsData(List.of(
                item(NOTICE_1, 12000L, FISCAL_CODE_1), item(NOTICE_1, 5000L, FISCAL_CODE_1)));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_sameNoticeWithoutPayeeDifferentAmounts_rejected() {
        MessageContent content = content().paymentsData(List.of(
                item(NOTICE_1, 12000L, null), item(NOTICE_1, 5000L, null)));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_sameNoticeDifferentPayees_accepted() {
        MessageContent content = content().paymentsData(List.of(
                item(NOTICE_1, 12000L, FISCAL_CODE_1), item(NOTICE_1, 12000L, FISCAL_CODE_2)));

        assertThatCode(() -> validator.validate(content)).doesNotThrowAnyException();
    }

    @Test
    void validate_sameNoticeOneWithPayeeOneWithout_accepted() {
        MessageContent content = content().paymentsData(List.of(
                item(NOTICE_1, 12000L, FISCAL_CODE_1), item(NOTICE_1, 12000L, null)));

        assertThatCode(() -> validator.validate(content)).doesNotThrowAnyException();
    }

    @Test
    void validate_differentNotices_accepted() {
        MessageContent content = content().paymentsData(List.of(
                item(NOTICE_1, 12000L, null), item(NOTICE_2, 12000L, null)));

        assertThatCode(() -> validator.validate(content)).doesNotThrowAnyException();
    }

    @Test
    void validate_nullItem_rejected() {
        MessageContent content = content().paymentsData(Arrays.asList(null, item(NOTICE_1, 12000L, null)));

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(PaymentsDataValidationException.class);
    }

    @Test
    void validate_nullContent_accepted() {
        assertThatCode(() -> validator.validate(null)).doesNotThrowAnyException();
    }

    @Test
    void validate_noPaymentFields_accepted() {
        assertThatCode(() -> validator.validate(content())).doesNotThrowAnyException();
    }

    @Test
    void validate_onlyPaymentData_accepted() {
        MessageContent content = content().paymentData(new PaymentData(12000L, NOTICE_1));

        assertThatCode(() -> validator.validate(content)).doesNotThrowAnyException();
    }

    private static MessageContent content() {
        return new MessageContent("@io:OK_READ_THEN_PAID", "body");
    }

    private static PaymentsDataItem item(String noticeNumber, Long amount, String payeeFiscalCode) {
        PaymentsDataItem item = new PaymentsDataItem(amount, noticeNumber);
        if (payeeFiscalCode != null) {
            item.payee(new Payee(payeeFiscalCode));
        }
        return item;
    }

    private static List<PaymentsDataItem> distinctItems(int count) {
        List<PaymentsDataItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            items.add(item("2658523495894522" + (10 + i), 12000L, null));
        }
        return items;
    }
}

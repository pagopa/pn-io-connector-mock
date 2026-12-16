package it.pagopa.pn.ioconnectormock.service;

import it.pagopa.pn.ioconnectormock.config.PnIoConnectorMockConfig;
import it.pagopa.pn.ioconnectormock.exception.PaymentsDataValidationException;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.MessageContent;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.PaymentsDataItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class PaymentsDataValidator {

    private final PnIoConnectorMockConfig config;

    public void validate(MessageContent content) {
        if (content == null) {
            return;
        }
        List<PaymentsDataItem> paymentsData = content.getPaymentsData();
        if (content.getPaymentData() != null && paymentsData != null) {
            throw new PaymentsDataValidationException("payment_data and payments_data cannot be used together");
        }
        if (paymentsData == null) {
            return;
        }
        int maxItems = config.getPaymentsDataMaxItems();
        if (paymentsData.size() > maxItems) {
            throw new PaymentsDataValidationException(
                    "payments_data cannot contain more than " + maxItems + " items");
        }
        Set<NoticeKey> seen = new HashSet<>();
        for (PaymentsDataItem item : paymentsData) {
            if (item == null) {
                throw new PaymentsDataValidationException("payments_data items cannot be null");
            }
            NoticeKey key = new NoticeKey(
                    item.getNoticeNumber(),
                    item.getPayee() != null ? item.getPayee().getFiscalCode() : null);
            if (!seen.add(key)) {
                throw new PaymentsDataValidationException(
                        "payments_data contains duplicated notice_number " + key.noticeNumber()
                                + " for the same payee");
            }
        }
    }

    private record NoticeKey(String noticeNumber, String payeeFiscalCode) {
    }
}

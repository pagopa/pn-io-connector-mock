package it.pagopa.pn.ioconnectormock.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.FiscalCodePayload;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.MessageContent;
import it.pagopa.pn.ioconnectormock.generated.openapi.server.v1.dto.NewMessage;
import it.pagopa.pn.ioconnectormock.localstack.LocalStackTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.stream.Stream;

import static it.pagopa.pn.ioconnectormock.exception.PaymentsDataValidationException.ERROR_CODE_PAYMENTS_DATA_VALIDATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(LocalStackTestConfig.class)
class IOMockControllerIntegrationTest {

    private static final String SEQUENCE_NAME = "OK_READ_THEN_PAID";
    private static final String FISCAL_CODE = "RSSMRA80A01H501U";
    private static final String PROFILES = "/io-connector-mock/profiles";
    private static final String MESSAGES = "/io-connector-mock/messages";
    private static final String NOTICE_1 = "265852349589452273";
    private static final String NOTICE_2 = "265852349589452281";
    private static final String PAYEE_FISCAL_CODE = "38291048166";
    private static final String ITEM_1 = q("{'amount':12000,'notice_number':'" + NOTICE_1 + "'}");
    private static final String ITEM_2 = q("{'amount':12000,'notice_number':'" + NOTICE_2 + "'}");
    private static final String PAYEE = q("'payee':{'fiscal_code':'" + PAYEE_FISCAL_CODE + "'}");
    private static final String OTHER_PAYEE_FISCAL_CODE = "12345678901";
    private static final String OTHER_PAYEE = q("'payee':{'fiscal_code':'" + OTHER_PAYEE_FISCAL_CODE + "'}");
    private static final String ITEM_1_WITH_PAYEE = q("{'amount':12000,'notice_number':'" + NOTICE_1 + "',") + PAYEE + "}";
    private static final String ITEM_2_WITH_PAYEE = q("{'amount':12000,'notice_number':'" + NOTICE_2 + "',") + PAYEE + "}";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void profileAllowedByDefault() throws Exception {
        mockMvc.perform(post(PROFILES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new FiscalCodePayload(FISCAL_CODE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sender_allowed").value(true));
    }

    @Test
    void submitWithoutMarkerReturns400() throws Exception {
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(newMessage("no marker here"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submitWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fiscal_code\":\"" + FISCAL_CODE + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void headerNotRequired() throws Exception {
        MvcResult result = mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(newMessage("@io:" + SEQUENCE_NAME))))
                .andExpect(status().isCreated())
                .andReturn();
        assertThat(result.getResponse().getContentAsString()).contains("MOCK-OK_READ_THEN_PAID");
    }

    @Test
    void submitUnknownSequenceReturns400() throws Exception {
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(newMessage("@io:UNKNOWN_SEQUENCE"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submitWithoutMarkerAndInvalidPaymentsReturnsPaymentsDataValidationError() throws Exception {
        String body = "{\"fiscal_code\":\"" + FISCAL_CODE + "\",\"content\":{\"subject\":\"no marker here\","
                + "\"markdown\":\"body\"," + paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "'")
                + "," + paymentsData(ITEM_2) + "}}";
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value(ERROR_CODE_PAYMENTS_DATA_VALIDATION));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPaymentContents")
    void submitWithInvalidPaymentContentReturns400(String description, String contentFields) throws Exception {
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody(contentFields)))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("paymentsDataValidationViolations")
    void submitWithPaymentsDataViolationReturnsValidationError(String description, String contentFields) throws Exception {
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody(contentFields)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value(ERROR_CODE_PAYMENTS_DATA_VALIDATION));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validPaymentContents")
    void submitWithValidPaymentContentReturns201(String description, String contentFields) throws Exception {
        mockMvc.perform(post(MESSAGES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody(contentFields)))
                .andExpect(status().isCreated());
    }

    private static Stream<Arguments> invalidPaymentContents() {
        return Stream.of(
                Arguments.of("payment_data amount zero", paymentData("'amount':0,'notice_number':'" + NOTICE_1 + "'")),
                Arguments.of("payment_data amount missing", paymentData("'notice_number':'" + NOTICE_1 + "'")),
                Arguments.of("payment_data amount above max", paymentData("'amount':10000000000,'notice_number':'" + NOTICE_1 + "'")),
                Arguments.of("payment_data notice_number too short", paymentData("'amount':12000,'notice_number':'123'")),
                Arguments.of("payment_data notice_number wrong first digit", paymentData("'amount':12000,'notice_number':'465852349589452273'")),
                Arguments.of("payment_data notice_number missing", paymentData("'amount':12000")),
                Arguments.of("payment_data payee fiscal_code 10 digits", paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "','payee':{'fiscal_code':'3829104816'}")),
                Arguments.of("payment_data payee fiscal_code letters", paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "','payee':{'fiscal_code':'ABCDEFGHIJK'}")),
                Arguments.of("payment_data payee without fiscal_code", paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "','payee':{}")),
                Arguments.of("payments_data item amount zero", paymentsData("{'amount':0,'notice_number':'" + NOTICE_2 + "'}")),
                Arguments.of("payments_data item amount missing", paymentsData("{'notice_number':'" + NOTICE_2 + "'}")),
                Arguments.of("payments_data item amount above max", paymentsData("{'amount':10000000000,'notice_number':'" + NOTICE_2 + "'}")),
                Arguments.of("payments_data item notice_number too short", paymentsData("{'amount':12000,'notice_number':'123'}")),
                Arguments.of("payments_data item notice_number wrong first digit", paymentsData("{'amount':12000,'notice_number':'465852349589452273'}")),
                Arguments.of("payments_data item notice_number missing", paymentsData("{'amount':12000}")),
                Arguments.of("payments_data item payee fiscal_code 10 digits", paymentsData("{'amount':12000,'notice_number':'" + NOTICE_2 + "','payee':{'fiscal_code':'3829104816'}}")),
                Arguments.of("payments_data item payee fiscal_code letters", paymentsData("{'amount':12000,'notice_number':'" + NOTICE_2 + "','payee':{'fiscal_code':'ABCDEFGHIJK'}}")),
                Arguments.of("payments_data item payee without fiscal_code", paymentsData("{'amount':12000,'notice_number':'" + NOTICE_2 + "','payee':{}}")),
                Arguments.of("payments_data empty", q("'payments_data':[]"))
        );
    }

    private static Stream<Arguments> paymentsDataValidationViolations() {
        return Stream.of(
                Arguments.of("payment_data and payments_data together", paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "'") + "," + paymentsData(ITEM_2)),
                Arguments.of("payments_data six distinct notices", distinctPaymentsData(6)),
                Arguments.of("payments_data same notice both without payee", paymentsData(ITEM_1)),
                Arguments.of("payments_data same notice same payee", q("'payments_data':[") + ITEM_1_WITH_PAYEE + "," + ITEM_1_WITH_PAYEE + "]"),
                Arguments.of("payments_data same notice same payee different amounts", q("'payments_data':[") + ITEM_1_WITH_PAYEE + "," + q("{'amount':5000,'notice_number':'" + NOTICE_1 + "',") + PAYEE + "}]"),
                Arguments.of("payments_data same notice without payee different amounts", paymentsData("{'amount':5000,'notice_number':'" + NOTICE_1 + "'}")),
                Arguments.of("payments_data null item", q("'payments_data':[null," + ITEM_1 + "]"))
        );
    }

    private static Stream<Arguments> validPaymentContents() {
        return Stream.of(
                Arguments.of("payment_data without payee", paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "'")),
                Arguments.of("payment_data with payee and invalid_after_due_date", paymentData("'amount':12000,'notice_number':'" + NOTICE_1 + "','invalid_after_due_date':true," + PAYEE)),
                Arguments.of("payment_data amount 9999999999", paymentData("'amount':9999999999,'notice_number':'" + NOTICE_1 + "'")),
                Arguments.of("payment_data amount 3000000000", paymentData("'amount':3000000000,'notice_number':'" + NOTICE_1 + "'")),
                Arguments.of("payment_data explicit null", q("'payment_data':null")),
                Arguments.of("payments_data explicit null", q("'payments_data':null")),
                Arguments.of("payments_data single item", q("'payments_data':[" + ITEM_1 + "]")),
                Arguments.of("payments_data two items without payee", paymentsData(ITEM_2)),
                Arguments.of("payments_data two items with payee", q("'payments_data':[") + ITEM_1_WITH_PAYEE + "," + ITEM_2_WITH_PAYEE + "]"),
                Arguments.of("payments_data item with invalid_after_due_date ignored", paymentsData("{'amount':12000,'notice_number':'" + NOTICE_2 + "','invalid_after_due_date':true}")),
                Arguments.of("payments_data item amount 9999999999", paymentsData("{'amount':9999999999,'notice_number':'" + NOTICE_2 + "'}")),
                Arguments.of("payments_data item amount 3000000000", paymentsData("{'amount':3000000000,'notice_number':'" + NOTICE_2 + "'}")),
                Arguments.of("no payment fields", ""),
                Arguments.of("payments_data five distinct notices", distinctPaymentsData(5)),
                Arguments.of("payments_data same notice different payees", q("'payments_data':[") + ITEM_1_WITH_PAYEE + "," + q("{'amount':12000,'notice_number':'" + NOTICE_1 + "',") + OTHER_PAYEE + "}]"),
                Arguments.of("payments_data same notice one with payee one without", q("'payments_data':[") + ITEM_1_WITH_PAYEE + "," + ITEM_1 + "]")
        );
    }

    private static String distinctPaymentsData(int count) {
        StringBuilder items = new StringBuilder(q("'payments_data':["));
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                items.append(",");
            }
            items.append(q("{'amount':12000,'notice_number':'2658523495894522" + (10 + i) + "'}"));
        }
        return items.append("]").toString();
    }

    private static String paymentData(String fields) {
        return q("'payment_data':{" + fields + "}");
    }

    private static String paymentsData(String secondItem) {
        return q("'payments_data':[" + ITEM_1 + "," + secondItem + "]");
    }

    private static String q(String value) {
        return value.replace('\'', '"');
    }

    private static String rawBody(String contentFields) {
        String extra = contentFields.isEmpty() ? "" : "," + contentFields;
        return "{\"fiscal_code\":\"" + FISCAL_CODE + "\",\"content\":{\"subject\":\"@io:" + SEQUENCE_NAME
                + "\",\"markdown\":\"body\"" + extra + "}}";
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private NewMessage newMessage(String subject) {
        return new NewMessage(FISCAL_CODE, new MessageContent(subject, "body"))
                .featureLevelType(NewMessage.FeatureLevelTypeEnum.ADVANCED);
    }
}

package com.samarpan.expenseservice.service;

import com.samarpan.expenseservice.dto.ExpenseRequest;
import com.samarpan.expenseservice.entity.Category;
import com.samarpan.expenseservice.exception.SmsParsingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmsParserServiceTest {

    private final SmsParserService parser = new SmsParserService();

    // sms, amount, merchant, category, date ("" = no date in the SMS, so today)
    static Stream<Arguments> bankMessages() {
        return Stream.of(
                Arguments.of("Rs.450 spent on your card at Swiggy on 08-12-2026",
                        "450.00", "Swiggy", Category.FOOD, "2026-12-08"),
                Arguments.of("Rs 1,200.50 debited from A/c XX1234 to Uber India on 05/12/2026. Not you? Call 1800",
                        "1200.50", "Uber India", Category.TRAVEL, "2026-12-05"),
                Arguments.of("INR 2,999.00 spent at AMAZON PAY INDIA on 01-11-2026. Avl bal INR 10,000",
                        "2999.00", "AMAZON PAY INDIA", Category.SHOPPING, "2026-11-01"),
                Arguments.of("\u20B9649 paid to Netflix via UPI. Ref 123456",
                        "649.00", "Netflix", Category.ENTERTAINMENT, ""),
                Arguments.of("Your a/c is debited with Rs.399 for Airtel recharge on 03-12-2026",
                        "399.00", "Unknown", Category.BILLS, "2026-12-03"),
                Arguments.of("Rs. 820 spent at Apollo Pharmacy on 28/11/2026",
                        "820.00", "Apollo Pharmacy", Category.HEALTH, "2026-11-28"),
                Arguments.of("INR 150 spent at Chai Point on 02-12-2026",
                        "150.00", "Chai Point", Category.OTHER, "2026-12-02"),
                Arguments.of("Payment of Rs 1,500 made on BookMyShow",
                        "1500.00", "BookMyShow", Category.ENTERTAINMENT, ""));
    }

    @ParameterizedTest
    @MethodSource("bankMessages")
    void parsesRealLookingBankMessages(String sms, String amount, String merchant,
                                       Category category, String date) {
        ExpenseRequest result = parser.parse(sms);

        assertThat(result.amount()).isEqualByComparingTo(amount);
        assertThat(result.merchant()).isEqualTo(merchant);
        assertThat(result.category()).isEqualTo(category);
        assertThat(result.expenseDate()).isEqualTo(date.isEmpty() ? LocalDate.now() : LocalDate.parse(date));
        assertThat(result.currency()).isEqualTo("INR");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Your OTP for login is 482913. Do not share it.",
            "Rs.5,000 credited to your account XX1234 on 01-12-2026",
            "Hurry! Flat 50% off at Myntra this weekend"
    })
    void nonDebitMessagesAreRejected(String sms) {
        assertThatThrownBy(() -> parser.parse(sms))
                .isInstanceOf(SmsParsingException.class)
                .hasMessageContaining("debit");
    }

    @Test
    void debitMessageWithoutAmountIsRejected() {
        assertThatThrownBy(() -> parser.parse("Your card was debited at Swiggy"))
                .isInstanceOf(SmsParsingException.class)
                .hasMessageContaining("amount");
    }

    @Test
    void futureDateFallsBackToToday() {
        ExpenseRequest result = parser.parse("Rs.100 spent at Swiggy on 01-01-2099");
        assertThat(result.expenseDate()).isEqualTo(LocalDate.now());
    }
}

package com.calderbridge.banking.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import org.springframework.boot.jackson.JsonComponent;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Every {@link BigDecimal} in this API is money, and every one is written as a JSON <b>string</b> with exactly
 * two decimal places: {@code "1250.00"}, never {@code 1250} or {@code 1250.0}. A JSON number becomes a binary
 * floating-point value in most clients, and money is counted, not measured. Requests may send a string or a
 * number; strings are preferred.
 */
@JsonComponent
public class MoneyJson extends JsonSerializer<BigDecimal> {

    @Override
    public void serialize(BigDecimal value, JsonGenerator generator, SerializerProvider provider) throws IOException {
        generator.writeString(value.setScale(2, RoundingMode.HALF_UP).toPlainString());
    }

    /** "£24,440.00", for messages a person reads. */
    public static String pounds(BigDecimal value) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.UK);
        return format.format(value.setScale(2, RoundingMode.HALF_UP));
    }
}

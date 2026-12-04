package com.example.notificationservice.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class IndianCurrencyFormatter {

    private IndianCurrencyFormatter() {}

    public static String formatRupees(BigDecimal amount) {
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_EVEN);
        String absolute = rounded.abs().toPlainString();
        int decimalPoint = absolute.indexOf('.');
        String integerPart = absolute.substring(0, decimalPoint);
        StringBuilder grouped = new StringBuilder();

        if (integerPart.length() <= 3) {
            grouped.append(integerPart);
        } else {
            String prefix = integerPart.substring(0, integerPart.length() - 3);
            int firstGroupLength = prefix.length() % 2;
            if (firstGroupLength == 0) {
                firstGroupLength = 2;
            }
            grouped.append(prefix, 0, firstGroupLength);
            for (int i = firstGroupLength; i < prefix.length(); i += 2) {
                grouped.append(',').append(prefix, i, i + 2);
            }
            grouped.append(',').append(integerPart.substring(integerPart.length() - 3));
        }

        return (rounded.signum() < 0 ? "-" : "")
                + "\u20B9" + grouped + absolute.substring(decimalPoint);
    }
}

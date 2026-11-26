package com.javabank.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting helpers used from templates as ${@fmt.money(x)} and ${@fmt.dateTime(x)}. */
@Component("fmt")
public class Formats {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public String money(BigDecimal value) {
        if (value == null) return "";
        // DecimalFormat is not thread-safe, so build one per call
        return "\u20B1" + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }
    public String dateTime(LocalDateTime value) { return value == null ? "" : DATE_TIME.format(value); }
    public String date(LocalDate value) { return value == null ? "" : DATE.format(value); }
}

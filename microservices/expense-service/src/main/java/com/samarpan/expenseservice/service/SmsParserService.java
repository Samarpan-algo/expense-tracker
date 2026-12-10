package com.samarpan.expenseservice.service;

import com.samarpan.expenseservice.dto.ExpenseRequest;
import com.samarpan.expenseservice.entity.Category;
import com.samarpan.expenseservice.exception.SmsParsingException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a bank SMS into an ExpenseRequest using plain Java regular expressions (no external API).
 *
 * Example: "Rs.450 spent on your card at Swiggy on 08-12-2026"
 *   -> amount 450.00, merchant "Swiggy", category FOOD, date 2026-12-08
 */
@Service
public class SmsParserService {

    // Words that mean money left the account. Without one of these, the SMS is not an expense.
    private static final Pattern DEBIT_WORDS = Pattern.compile(
            "\\b(spent|debited|paid|payment|purchase|sent|withdrawn)\\b", Pattern.CASE_INSENSITIVE);

    // Currency marker, then a number like 450 / 1,200.50  ->  group(1) is the number.
    // "₹" is the rupee sign; "rs\.?" matches "Rs" and "Rs."
    private static final Pattern AMOUNT = Pattern.compile(
            "(?:rs\\.?|inr|₹)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", Pattern.CASE_INSENSITIVE);

    // dd-MM-yyyy or dd/MM/yyyy
    private static final Pattern DATE = Pattern.compile("\\b(\\d{2})[-/](\\d{2})[-/](\\d{4})\\b");

    /*
     * Merchant = the words after "at" / "to" / "on", stopping before:
     *   " on <date>", " via", " ref", " using", a sentence break (". " , ";") or the end of the SMS.
     * "at" is tried first, because "on" also appears in phrases like "spent on your card".
     */
    private static final String MERCHANT_END =
            "(?=\\s+on\\s+\\d|\\s+(?:via|ref|using|from)\\b|\\s*[.,;](?:\\s|$)|\\s*$)";
    private static final List<Pattern> MERCHANT_PATTERNS = List.of(
            Pattern.compile("\\bat\\s+([A-Za-z0-9][A-Za-z0-9&'._ -]*?)" + MERCHANT_END, Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bto\\s+([A-Za-z0-9][A-Za-z0-9&'._ -]*?)" + MERCHANT_END, Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bon\\s+(?!your\\b)([A-Za-z][A-Za-z0-9&'._ -]*?)" + MERCHANT_END, Pattern.CASE_INSENSITIVE));

    // Keyword -> category. LinkedHashMap keeps the insertion order, so the first match wins.
    private static final Map<String, Category> CATEGORY_KEYWORDS = new LinkedHashMap<>();

    static {
        for (String k : List.of("swiggy", "zomato", "dominos")) CATEGORY_KEYWORDS.put(k, Category.FOOD);
        for (String k : List.of("uber", "ola", "irctc")) CATEGORY_KEYWORDS.put(k, Category.TRAVEL);
        for (String k : List.of("amazon", "flipkart", "myntra")) CATEGORY_KEYWORDS.put(k, Category.SHOPPING);
        for (String k : List.of("electricity", "recharge", "airtel", "jio")) CATEGORY_KEYWORDS.put(k, Category.BILLS);
        for (String k : List.of("netflix", "bookmyshow")) CATEGORY_KEYWORDS.put(k, Category.ENTERTAINMENT);
        for (String k : List.of("pharmacy", "apollo")) CATEGORY_KEYWORDS.put(k, Category.HEALTH);
    }

    public ExpenseRequest parse(String sms) {
        if (sms == null || !DEBIT_WORDS.matcher(sms).find()) {
            throw new SmsParsingException("This message does not look like a debit/spend transaction");
        }

        BigDecimal amount = findAmount(sms);
        if (amount == null || amount.signum() <= 0) {
            throw new SmsParsingException("Could not find an amount in the message");
        }

        return new ExpenseRequest(amount, findMerchant(sms), findCategory(sms), "INR",
                findDate(sms), "Imported from SMS");
    }

    private BigDecimal findAmount(String sms) {
        Matcher m = AMOUNT.matcher(sms);
        if (!m.find()) {
            return null;
        }
        String number = m.group(1).replace(",", "");   // "1,200.50" -> "1200.50"
        return new BigDecimal(number).setScale(2, RoundingMode.HALF_UP);
    }

    private String findMerchant(String sms) {
        for (Pattern pattern : MERCHANT_PATTERNS) {
            Matcher m = pattern.matcher(sms);
            if (m.find()) {
                String merchant = m.group(1).trim();
                return merchant.length() > 100 ? merchant.substring(0, 100) : merchant;
            }
        }
        return "Unknown";
    }

    /** Whole-word keyword search, so "ola" does not match inside "Coca-Cola". */
    private Category findCategory(String sms) {
        String text = sms.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Category> entry : CATEGORY_KEYWORDS.entrySet()) {
            if (Pattern.compile("\\b" + entry.getKey() + "\\b").matcher(text).find()) {
                return entry.getValue();
            }
        }
        return Category.OTHER;
    }

    /** Date in the SMS, else today. A future date is treated as a typo and replaced by today. */
    private LocalDate findDate(String sms) {
        LocalDate today = LocalDate.now();
        Matcher m = DATE.matcher(sms);
        if (!m.find()) {
            return today;
        }
        try {
            LocalDate date = LocalDate.of(Integer.parseInt(m.group(3)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
            return date.isAfter(today) ? today : date;
        } catch (DateTimeException e) {   // e.g. 31-02-2026
            return today;
        }
    }
}

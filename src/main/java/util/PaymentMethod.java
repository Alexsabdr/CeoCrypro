package util;

import exception.ValidationException;

import java.time.YearMonth;
import java.util.List;

public final class PaymentMethod {

    public static final String CARD = "card";
    public static final String SBP = "sbp";

    public static final List<String> SBP_BANKS = List.of(
            "Сбербанк", "Т-Банк", "Альфа-Банк", "ВТБ", "Газпромбанк", "Райффайзенбанк", "Озон Банк", "Яндекс Банк");

    private PaymentMethod() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static String check(String method, String cardNumber, String cardExpiry,
                               String cardCvv, String phone, String bank) {
        if (CARD.equals(method)) {
            return checkCard(cardNumber, cardExpiry, cardCvv);
        }
        if (SBP.equals(method)) {
            return checkSbp(phone, bank);
        }
        throw new ValidationException("Выберите способ: карта или СБП");
    }

    public static String checkCard(String number, String expiry, String cvv) {
        String digits = checkCardNumber(number);
        checkExpiry(expiry);
        if (cvv == null || !cvv.trim().matches("\\d{3}")) {
            throw new ValidationException("CVV — 3 цифры на обороте карты");
        }
        return mask(digits);
    }

    public static String checkCardForWithdraw(String number) {
        return mask(checkCardNumber(number));
    }

    public static String checkSbp(String phone, String bank) {
        if (phone == null) {
            throw new ValidationException("Укажите номер телефона");
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() == 11 && (digits.startsWith("7") || digits.startsWith("8"))) {
            digits = digits.substring(1);
        }
        if (digits.length() != 10 || !digits.startsWith("9")) {
            throw new ValidationException("Номер телефона в формате +7 9XX XXX-XX-XX");
        }
        if (bank == null || !SBP_BANKS.contains(bank)) {
            throw new ValidationException("Выберите банк");
        }
        return "СБП +7 *** ***-" + digits.substring(6, 8) + "-" + digits.substring(8) + ", " + bank;
    }

    private static String checkCardNumber(String number) {
        if (number == null) {
            throw new ValidationException("Укажите номер карты");
        }
        String digits = number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{16}")) {
            throw new ValidationException("Номер карты — 16 цифр");
        }
        if (!luhn(digits)) {
            throw new ValidationException("Неверный номер карты");
        }
        return digits;
    }

    private static boolean luhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    private static void checkExpiry(String expiry) {
        if (expiry == null || !expiry.trim().matches("\\d{2}/\\d{2}")) {
            throw new ValidationException("Срок действия в формате ММ/ГГ");
        }
        int month = Integer.parseInt(expiry.trim().substring(0, 2));
        int year = 2000 + Integer.parseInt(expiry.trim().substring(3));
        if (month < 1 || month > 12) {
            throw new ValidationException("Срок действия в формате ММ/ГГ");
        }
        if (YearMonth.of(year, month).isBefore(YearMonth.now())) {
            throw new ValidationException("Срок действия карты истёк");
        }
    }

    private static String mask(String digits) {
        String system = switch (digits.charAt(0)) {
            case '2' -> "Мир";
            case '4' -> "Visa";
            case '5' -> "Mastercard";
            default -> "Карта";
        };
        return system + " •••• " + digits.substring(12);
    }
}

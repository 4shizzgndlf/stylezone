package dk.ek.stylezone.dtos;

import dk.ek.stylezone.models.Purchase;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record ReceiptDto(long number, String date, List<String> lines, String total, String email) {
    public static ReceiptDto from(Purchase purchase) {
        var order = purchase.getShopOrder();
        var date = purchase.getOrderedAt().format(DateTimeFormatter.ofPattern("dd.MM.yyyy 'kl.' HH:mm"));
        var currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("da-DK"));
        return new ReceiptDto(purchase.getId(), date, order.getItems().lines().toList(),
                currency.format(order.getAmount() / 100.0), order.getEmail());
    }
}

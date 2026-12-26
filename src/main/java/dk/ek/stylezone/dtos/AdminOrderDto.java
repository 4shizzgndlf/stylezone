package dk.ek.stylezone.dtos;

import dk.ek.stylezone.repositories.ShopOrderRepository.OrderRow;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record AdminOrderDto(Long number, String date, String username, String email,
                            List<String> lines, String total, String status, boolean unread) {
    public static AdminOrderDto from(OrderRow row) {
        String status = switch (row.getStatus()) {
            case "paid" -> "Betalt";
            case "failed" -> "Ikke gennemført";
            default -> "Afventer betaling";
        };
        boolean unread = row.getNumber() != null && row.getViewed() == null && "paid".equals(row.getStatus());
        var date = row.getOrderedAt().format(DateTimeFormatter.ofPattern("dd.MM.yyyy 'kl.' HH:mm"));
        var total = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("da-DK")).format(row.getAmount() / 100.0);
        return new AdminOrderDto(row.getNumber(), date, row.getUsername(), row.getEmail(),
                row.getItems().lines().toList(), total, status, unread);
    }
}

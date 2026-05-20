import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class JsonParserExample {

    private static final String TG_TOKEN = "8533936416:AAGAF7Lm3osoJx9od-7w2scI5GkJBqSmrVU";
    private static final String TG_CHAT_ID = "1331362541";

    // pmax=100 — цена до 100 руб, сортировка по цене (выгоднее = дешевле)
    private static final String MARKET_URL =
            "https://api.lzt.market/roblox?pmax=100&order_by=price_to_up&count=1000";

    private static final String LOLZ_TOKEN = "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzUxMiJ9.eyJzdWIiOjEwNDgwMTY5LCJpc3MiOiJsenQiLCJpYXQiOjE3NzkyOTU1MDksImp0aSI6Ijk3NzAxMCIsInNjb3BlIjoiYmFzaWMgcmVhZCBwb3N0IGNvbnZlcnNhdGUgcGF5bWVudCBpbnZvaWNlIGNoYXRib3ggbWFya2V0IiwiZXhwIjoxOTM2OTc1NTA5fQ.fKWM2CzkBQXj_WyZs7G1jhKZ-x4T44RHIx5vyclMw66aBjlQCtg7MPODN4Eg33lWudjkL0syG9lOWH0z_CPfRgxjphOXYKKsmol9bpe7Y6GSwskn3k5e6672P5W8q8ol4Q0YdfxctB_GaZenXGpNHyr1JXlq15Euul2mr5rrY0Y";

    // Минимальная стоимость инвентаря в робуксах
    private static final int MIN_INVENTORY_ROBUX = 899;

    // Топ N лучших предложений
    private static final int TOP_COUNT = 10;

    public static void main(String[] args) {
        System.out.println("🤖 Бот-парсер запущен (проверка раз в 30 мин)...");
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(JsonParserExample::checkMarket, 0, 30, TimeUnit.MINUTES);
    }

    private static void checkMarket() {
        try {
            System.out.println("\n🔄 Запрашиваем объявления с LZT Market...");
            String jsonResponse = downloadJson(MARKET_URL, LOLZ_TOKEN);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(jsonResponse);
            JsonNode itemsNode = rootNode.get("items");

            if (itemsNode == null || !itemsNode.isArray()) {
                System.out.println("❌ Список 'items' не найден в ответе API.");
                return;
            }

            GameOffer[] allOffers = mapper.treeToValue(itemsNode, GameOffer[].class);

            // Фильтруем: только те, у кого инвентарь >= 900 робуксов
            List<GameOffer> filtered = new ArrayList<>();
            for (GameOffer offer : allOffers) {
                int inventoryValue = parseInventory(offer.getInventoryValue());
                if (inventoryValue > MIN_INVENTORY_ROBUX) {  // ← ПОСЛЕ ЗАМЕНЫ
                    filtered.add(offer);
                }
            }

            if (filtered.isEmpty()) {
                System.out.println("⚠️ Нет подходящих лотов (инвентарь >= 900 робуксов, цена <= 100 руб).");
                sendToTelegram("⚠️ Подходящих лотов не найдено (инвентарь ≥ 900 robux, цена ≤ 100 руб).");
                return;
            }

            // Сортируем по соотношению инвентарь/цена (выгодность = больше робуксов за меньше рублей)
            filtered.sort((a, b) -> {
                double ratioA = parseInventory(a.getInventoryValue()) / (a.getPrice() + 0.01);
                double ratioB = parseInventory(b.getInventoryValue()) / (b.getPrice() + 0.01);
                return Double.compare(ratioB, ratioA); // по убыванию выгодности
            });

            // Берём топ 10
            List<GameOffer> top = filtered.subList(0, Math.min(TOP_COUNT, filtered.size()));

            System.out.println("✅ Найдено подходящих: " + filtered.size() + ". Отправляю топ " + top.size() + " в Telegram...");

            // Заголовок
            sendToTelegram("🏆 *ТОП " + top.size() + " выгодных Roblox аккаунтов* (цена ≤ 100 руб, инвентарь ≥ 900 robux)\n━━━━━━━━━━━━━━━━━━");
            Thread.sleep(1000);

            int rank = 1;
            for (GameOffer offer : top) {
                int inventoryValue = parseInventory(offer.getInventoryValue());
                double ratio = inventoryValue / (offer.getPrice() + 0.01);

                String message = String.format(
                        "🥇 *#%d | Выгодность: %.1f robux/руб*\n\n" +
                                "📌 %s\n" +
                                "💵 Цена: *%.2f руб.*\n" +
                                "🎒 Инвентарь: *%d Robux*\n" +
                                "💳 Баланс: %s Robux\n" +
                                "🎟 Геймпассы: %s\n\n" +
                                "🔗 https://lzt.market/%d/",
                        rank,
                        ratio,
                        offer.getTitle(),
                        offer.getPrice(),
                        inventoryValue,
                        offer.getRobuxBalance(),
                        offer.getGamepasses(),
                        offer.getId()
                );

                sendToTelegram(message);
                rank++;
                Thread.sleep(1000);
            }

            System.out.println("✅ Топ успешно отправлен в Telegram.");

        } catch (Exception e) {
            System.out.println("❌ Ошибка парсера: " + e.getMessage());
        }
    }

    // Парсим строку инвентаря "2 108" → 2108
    private static int parseInventory(String raw) {
        if (raw == null || raw.equals("0")) return 0;
        try {
            return Integer.parseInt(raw.replaceAll("[^\\d]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private static String downloadJson(String urlAddress, String token) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(urlAddress))
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + token)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("LZT вернул ошибку " + response.statusCode() + ". Тело: " + response.body());
        }
        return response.body();
    }

    private static void sendToTelegram(String text) {
        try {
            HttpClient client = HttpClient.newHttpClient();
            String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);
            String tgUrl = String.format(
                    "https://api.telegram.org/bot%s/sendMessage?chat_id=%s&text=%s&parse_mode=Markdown",
                    TG_TOKEN, TG_CHAT_ID, encodedText
            );
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(tgUrl)).GET().build();
            client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            System.out.println("Ошибка отправки в Telegram: " + e.getMessage());
        }
    }
}
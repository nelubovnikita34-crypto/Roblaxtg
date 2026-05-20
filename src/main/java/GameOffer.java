import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GameOffer {

    @JsonProperty("item_id")
    private int id;

    @JsonProperty("title")
    private String title;

    @JsonProperty("price")
    private double price;

    // Баланс робуксов на аккаунте
    @JsonProperty("roblox_robux")
    private int robux;

    // Стоимость инвентаря в робуксах
    @JsonProperty("roblox_inventory_price")
    private String inventoryPrice;

    // Геймпассы (сумма робуксов в геймпассах)
    @JsonProperty("roblox_game_pass_total_robux")
    private int gamePassTotalRobux;

    // Никнейм
    @JsonProperty("roblox_username")
    private String username;

    // Страна
    @JsonProperty("roblox_country")
    private String country;

    // Offsale вещей
    @JsonProperty("roblox_offsale_count")
    private int offsaleCount;

    // Геттеры
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title != null ? title : "Roblox"; }
    public void setTitle(String title) { this.title = title; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getRobuxBalance() { return String.valueOf(robux); }
    public void setRobux(int robux) { this.robux = robux; }

    // Инвентарь в робуксах (roblox_inventory_price)
    public String getInventoryValue() {
        return inventoryPrice != null ? inventoryPrice : "0";
    }
    public void setInventoryPrice(String inventoryPrice) {
        this.inventoryPrice = inventoryPrice;
    }

    public String getGamepasses() { return String.valueOf(gamePassTotalRobux); }
    public void setGamePassTotalRobux(int gamePassTotalRobux) { this.gamePassTotalRobux = gamePassTotalRobux; }

    public String getUsername() { return username != null ? username : "—"; }
    public void setUsername(String username) { this.username = username; }

    public String getCountry() { return country != null ? country : "—"; }
    public void setCountry(String country) { this.country = country; }

    public int getOffsaleCount() { return offsaleCount; }
    public void setOffsaleCount(int offsaleCount) { this.offsaleCount = offsaleCount; }
}
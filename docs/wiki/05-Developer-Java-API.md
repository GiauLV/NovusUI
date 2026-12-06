# 5. Developer Java API (`dev.novus.ui`)

NovusUI exposes a **Java-first public API** (`novusui-api`) with zero Kotlin type leakage.

---

## Getting the Service
```java
import dev.novus.ui.api.NovusUI;
import dev.novus.ui.api.NovusUIProvider;

NovusUI ui = NovusUIProvider.get();
```
*(Or retrieve `NovusUI.class` via Bukkit's `ServicesManager`.)*

---

## Building & Opening a UI Programmatically
See `novusui-examples/` (`ShopExamplePlugin`) for a complete working example:

```java
UiDocument doc = UiBuilder.document("my_shop")
    .page("main", page -> page
        .panel("bg", 160, 90, 640, 360, "#141824EE")
        .text("title", 200, 115, 300, 24, "My Shop")
        .button("buy_btn", 200, 170, 140, 32, "Buy Item", "buy_item")
    )
    .build();

ui.registerDocument(doc);
ui.registerAction("buy_item", ctx -> {
    ctx.player().sendMessage("Purchased!");
});

ui.open(player, "my_shop");
```

---

## Events
Listen to standard Bukkit events in `dev.novus.ui.api.event`:
- `UiSessionOpenEvent` (cancellable before opening)
- `UiSessionOpenedEvent`
- `UiSessionPageChangeEvent`
- `UiComponentInteractEvent` (click / hover / action routing)
- `UiSessionCloseEvent` (`CloseReason`)

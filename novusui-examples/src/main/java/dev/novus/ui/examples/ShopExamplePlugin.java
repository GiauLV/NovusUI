package dev.novus.ui.examples;

import dev.novus.ui.api.NovusUI;
import dev.novus.ui.api.NovusUIProvider;
import dev.novus.ui.api.UiBuilder;
import dev.novus.ui.api.event.UiComponentInteractEvent;
import dev.novus.ui.document.UiDocument;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Sample Paper plugin demonstrating {@link NovusUIProvider}, {@link UiBuilder},
 * custom {@code UiAction} callbacks, and Bukkit session events.
 */
public final class ShopExamplePlugin extends JavaPlugin implements Listener {

    public static final String SHOP_DOC_ID = "example_shop";

    @Override
    public void onEnable() {
        if (!NovusUIProvider.isRegistered()) {
            getLogger().warning("NovusUI is not registered; disabling ShopExamplePlugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        NovusUI novus = NovusUIProvider.get();
        novus.registerDocument(buildShopDocument());
        novus.registerAction("example_shop:buy_diamond_sword", ctx -> {
            Player player = Bukkit.getPlayer(ctx.getPlayerId());
            if (player != null) {
                player.getInventory().addItem(new ItemStack(Material.DIAMOND_SWORD, 1));
                player.sendMessage(Component.text("Purchased Diamond Sword from NovusUI Example Shop!"));
            }
        });

        getServer().getPluginManager().registerEvents(this, this);
        var cmd = getCommand("shopui");
        if (cmd != null) {
            cmd.setExecutor((sender, command, label, args) -> {
                if (sender instanceof Player player) {
                    NovusUIProvider.get().open(player, SHOP_DOC_ID);
                }
                return true;
            });
        }
    }

    public static UiDocument buildShopDocument() {
        return UiBuilder.document(SHOP_DOC_ID)
                .themeToken("accent", "#38BDF8")
                .page("main", page -> page
                        .title("NovusUI Example Shop")
                        .size(1920f, 1080f)
                        .root(root -> root
                                .background("#0F172ACC")
                                .child(UiBuilder.panel("shop_card")
                                        .bounds(460f, 220f, 1000f, 640f)
                                        .zOrder(1)
                                        .background("#1E293BEE")
                                        .border("#38BDF8", 2f)
                                        .child(UiBuilder.text("shop_title", "Example Server Shop")
                                                .bounds(500f, 250f, 920f, 60f)
                                                .zOrder(2)
                                                .color("#F8FAFC")
                                                .fontSize(32f))
                                        .child(UiBuilder.item("sword_icon", "minecraft:diamond_sword")
                                                .bounds(520f, 360f, 128f, 128f)
                                                .zOrder(2))
                                        .child(UiBuilder.button("buy_sword_btn", "Claim Diamond Sword")
                                                .bounds(680f, 384f, 440f, 80f)
                                                .zOrder(3)
                                                .background("#0284C7")
                                                .color("#FFFFFF")
                                                .action("example_shop:buy_diamond_sword"))
                                        .child(UiBuilder.button("close_btn", "Close")
                                                .bounds(760f, 720f, 400f, 76f)
                                                .zOrder(3)
                                                .background("#334155")
                                                .color("#F8FAFC")
                                                .action("close"))
                                )
                        )
                )
                .build();
    }

    @EventHandler
    public void onInteract(UiComponentInteractEvent event) {
        if (SHOP_DOC_ID.equals(event.getSession().getDocument().id())) {
            getLogger().fine(() -> "Player " + event.getPlayer().getName()
                    + " interacted with " + event.getComponentId());
        }
    }
}

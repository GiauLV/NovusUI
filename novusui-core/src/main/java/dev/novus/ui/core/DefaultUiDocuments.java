package dev.novus.ui.core;

import dev.novus.ui.api.UiBuilder;
import dev.novus.ui.document.UiDocument;

/**
 * Built-in default UI documents shipped with NovusUI so admins and players have an
 * immediate out-of-the-box welcome & showcase experience.
 */
public final class DefaultUiDocuments {

    public static final String WELCOME_DOC_ID = "welcome";

    private DefaultUiDocuments() {
    }

    public static UiDocument createWelcomeDocument() {
        return UiBuilder.document(WELCOME_DOC_ID)
                .themeToken("accent", "#38BDF8")
                .themeToken("surface", "#0F172A")
                .themeToken("text", "#F8FAFC")
                .page("main", page -> page
                        .title("Welcome to NovusUI")
                        .size(1920f, 1080f)
                        .root(root -> root
                                .background("#0B0F19CC")
                                .child(UiBuilder.panel("showcase_card")
                                        .bounds(360f, 160f, 1200f, 760f)
                                        .zOrder(1)
                                        .background("#131A2AF0")
                                        .border("#38BDF8", 2f)
                                        .child(UiBuilder.text("welcome_title", "NovusUI — Next-Gen Paper UI Engine")
                                                .bounds(420f, 210f, 1080f, 70f)
                                                .zOrder(2)
                                                .color("#F8FAFC")
                                                .fontSize(36f))
                                        .child(UiBuilder.text("welcome_subtitle", "Use /novusui setup to launch the In-Game Visual Editor")
                                                .bounds(420f, 290f, 1080f, 50f)
                                                .zOrder(2)
                                                .color("#94A3B8")
                                                .fontSize(22f))
                                        .child(UiBuilder.item("showcase_icon", "minecraft:nether_star")
                                                .bounds(440f, 380f, 128f, 128f)
                                                .zOrder(2))
                                        .child(UiBuilder.list("feature_list")
                                                .bounds(610f, 380f, 860f, 300f)
                                                .zOrder(2)
                                                .flex("column", 12f)
                                                .background("#1E293BAA")
                                                .child(UiBuilder.text("feat_1", "• Dual Backend: Screen BossBar + World Display Entities")
                                                        .bounds(630f, 400f, 820f, 40f).zOrder(3).color("#E2E8F0").fontSize(20f))
                                                .child(UiBuilder.text("feat_2", "• Zero-Restart Dynamic Updates & PAPI Support")
                                                        .bounds(630f, 452f, 820f, 40f).zOrder(3).color("#E2E8F0").fontSize(20f))
                                                .child(UiBuilder.text("feat_3", "• Safe Asset Import & Multi-Pack Staging")
                                                        .bounds(630f, 504f, 820f, 40f).zOrder(3).color("#E2E8F0").fontSize(20f)))
                                        .child(UiBuilder.button("btn_open_setup", "Open Setup Editor")
                                                .bounds(460f, 760f, 420f, 84f)
                                                .zOrder(3)
                                                .background("#0284C7")
                                                .color("#FFFFFF")
                                                .fontSize(22f)
                                                .action("open_setup"))
                                        .child(UiBuilder.button("btn_close", "Close")
                                                .bounds(1040f, 760f, 420f, 84f)
                                                .zOrder(3)
                                                .background("#334155")
                                                .color("#F8FAFC")
                                                .fontSize(22f)
                                                .action("close"))
                                )
                        )
                )
                .build();
    }
}

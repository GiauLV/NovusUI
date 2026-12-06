package dev.novus.ui.render.screen;

import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.Rect;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.SceneDiffEngine;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Encodes a {@link RenderLayer}'s {@link RenderNode} list into an Adventure {@link Component}
 * suitable for {@code BossBar.Color.WHITE} screen-space rendering with zero-width advance reset.
 */
public final class BossBarLayerEncoder {

    /**
     * Marker glyph used for solid/textured quads ({@code RectNode}, {@code SpriteNode}, {@code ItemNode}).
     */
    public static final char QUAD_MARKER_GLYPH = '\uE200';

    /**
     * Marker glyph used for the virtual pointer cursor on {@link RenderLayer#CURSOR}.
     */
    public static final char CURSOR_MARKER_GLYPH = '\uE201';

    /**
     * Assumed pixel width of {@link #QUAD_MARKER_GLYPH} and {@link #CURSOR_MARKER_GLYPH} in the RP font.
     */
    public static final int MARKER_GLYPH_ADVANCE = 8;

    private final BossBarBudget budget;

    public BossBarLayerEncoder() {
        this(new BossBarBudget());
    }

    public BossBarLayerEncoder(BossBarBudget budget) {
        this.budget = Objects.requireNonNull(budget, "budget");
    }

    public record EncodedLayer(
            RenderLayer layer,
            Component title,
            String plainEncoded,
            int charCount,
            int utf8Bytes,
            int netAdvance,
            int renderedNodes,
            int droppedNodes
    ) {
        public boolean isEmpty() {
            return renderedNodes == 0;
        }
    }

    /**
     * Encodes all visible nodes in {@code nodes} (plus {@code pointer} when {@code layer == CURSOR})
     * into a zero-advance {@link EncodedLayer} respecting {@link BossBarBudget}.
     */
    public EncodedLayer encode(
            RenderLayer layer,
            List<RenderNode> nodes,
            float viewportWidth,
            float viewportHeight,
            PointerState pointer
    ) {
        Objects.requireNonNull(layer, "layer");
        List<RenderNode> flat = SceneDiffEngine.flatten(nodes);

        float centerX = viewportWidth > 0f ? viewportWidth / 2.0f : 960.0f;
        float centerY = viewportHeight > 0f ? viewportHeight / 2.0f : 540.0f;

        TextComponent.Builder builder = Component.text();
        StringBuilder plain = new StringBuilder();
        int netAdvance = 0;
        int rendered = 0;
        int dropped = 0;

        for (RenderNode node : flat) {
            if (node instanceof RenderNode.ClipNode || node instanceof RenderNode.LayerNode) {
                continue;
            }
            if (!SceneDiffEngine.isVisible(node)) {
                continue;
            }

            EncodedFragment fragment = encodeNode(layer, node, centerX, centerY);
            if (fragment == null) {
                continue;
            }

            int nextChars = plain.length() + fragment.plain().length();
            int estimatedBytes = estimateComponentBytes(plain.length() + fragment.plain().length());
            if (!budget.fits(nextChars, estimatedBytes)) {
                dropped++;
                continue;
            }

            builder.append(fragment.component());
            plain.append(fragment.plain());
            netAdvance += fragment.netAdvance();
            rendered++;
        }

        if (layer == RenderLayer.CURSOR && pointer != null) {
            EncodedFragment cursorFrag = encodeCursor(pointer, centerX, centerY);
            int nextChars = plain.length() + cursorFrag.plain().length();
            int estimatedBytes = estimateComponentBytes(nextChars);
            if (budget.fits(nextChars, estimatedBytes)) {
                builder.append(cursorFrag.component());
                plain.append(cursorFrag.plain());
                netAdvance += cursorFrag.netAdvance();
                rendered++;
            } else {
                dropped++;
            }
        }

        Component title = builder.build();
        String serialized = GsonComponentSerializer.gson().serialize(title);
        int utf8Bytes = serialized.getBytes(StandardCharsets.UTF_8).length;

        return new EncodedLayer(
                layer,
                title,
                plain.toString(),
                plain.length(),
                utf8Bytes,
                netAdvance,
                rendered,
                dropped
        );
    }

    private EncodedFragment encodeNode(RenderLayer layer, RenderNode node, float centerX, float centerY) {
        return switch (node) {
            case RenderNode.RectNode rect -> encodeQuad(
                    MetadataColorEncoder.PrimitiveType.RECT,
                    layer,
                    rect.bounds(),
                    centerX,
                    centerY,
                    (rect.argbColor() >>> 25) & 0x7F
            );
            case RenderNode.SpriteNode sprite -> encodeQuad(
                    MetadataColorEncoder.PrimitiveType.SPRITE,
                    layer,
                    sprite.bounds(),
                    centerX,
                    centerY,
                    (sprite.tintArgb() >>> 25) & 0x7F
            );
            case RenderNode.ItemNode item -> encodeQuad(
                    MetadataColorEncoder.PrimitiveType.SPRITE,
                    layer,
                    item.bounds(),
                    centerX,
                    centerY,
                    Math.min(127, item.amount())
            );
            case RenderNode.GlyphRunNode glyph -> encodeGlyphRun(layer, glyph, centerX, centerY);
            case RenderNode.ClipNode _, RenderNode.LayerNode _ -> null;
        };
    }

    private EncodedFragment encodeQuad(
            MetadataColorEncoder.PrimitiveType type,
            RenderLayer layer,
            Rect bounds,
            float centerX,
            float centerY,
            int payload
    ) {
        int dx = Math.round(bounds.x() - centerX);
        int dy = Math.round(bounds.y() - centerY);
        int rgb = MetadataColorEncoder.encode(type, layer, dy, payload);

        String move = AdvanceEncoder.encodeAdvance(dx);
        String reset = AdvanceEncoder.resetToCenter(dx + MARKER_GLYPH_ADVANCE);

        String plain = move + QUAD_MARKER_GLYPH + reset;
        Component comp = Component.text()
                .append(Component.text(move))
                .append(Component.text(QUAD_MARKER_GLYPH, TextColor.color(rgb)))
                .append(Component.text(reset))
                .build();

        int net = AdvanceEncoder.decodeSpacingAdvance(move)
                + MARKER_GLYPH_ADVANCE
                + AdvanceEncoder.decodeSpacingAdvance(reset);
        return new EncodedFragment(comp, plain, net);
    }

    private EncodedFragment encodeGlyphRun(RenderLayer layer, RenderNode.GlyphRunNode glyph, float centerX, float centerY) {
        int dx = Math.round(glyph.bounds().x() - centerX);
        int dy = Math.round(glyph.bounds().y() - centerY);
        int textAdvance = AdvanceEncoder.estimateTextAdvance(glyph.text(), glyph.scale());

        int metaRgb = MetadataColorEncoder.encode(MetadataColorEncoder.PrimitiveType.GLYPH, layer, dy, 127);
        int textRgb = glyph.argbColor() & 0xFFFFFF;

        String move = AdvanceEncoder.encodeAdvance(dx);
        // Zero-width advance reset returns pen to center after the text run
        String reset = AdvanceEncoder.resetToCenter(dx + textAdvance);

        String plain = move + glyph.text() + reset;
        Component comp = Component.text()
                .append(Component.text(move, TextColor.color(metaRgb)))
                .append(Component.text(glyph.text(), TextColor.color(textRgb)))
                .append(Component.text(reset))
                .build();

        int net = AdvanceEncoder.decodeSpacingAdvance(move)
                + textAdvance
                + AdvanceEncoder.decodeSpacingAdvance(reset);
        return new EncodedFragment(comp, plain, net);
    }

    private EncodedFragment encodeCursor(PointerState pointer, float centerX, float centerY) {
        int dx = Math.round(pointer.virtualX() - centerX);
        int dy = Math.round(pointer.virtualY() - centerY);
        int payload = pointer.primaryDown() ? 1 : 0;
        int rgb = MetadataColorEncoder.encode(MetadataColorEncoder.PrimitiveType.CURSOR, RenderLayer.CURSOR, dy, payload);

        String move = AdvanceEncoder.encodeAdvance(dx);
        String reset = AdvanceEncoder.resetToCenter(dx + MARKER_GLYPH_ADVANCE);

        String plain = move + CURSOR_MARKER_GLYPH + reset;
        Component comp = Component.text()
                .append(Component.text(move))
                .append(Component.text(CURSOR_MARKER_GLYPH, TextColor.color(rgb)))
                .append(Component.text(reset))
                .build();

        int net = AdvanceEncoder.decodeSpacingAdvance(move)
                + MARKER_GLYPH_ADVANCE
                + AdvanceEncoder.decodeSpacingAdvance(reset);
        return new EncodedFragment(comp, plain, net);
    }

    private static int estimateComponentBytes(int charCount) {
        // Conservative upper bound for Adventure JSON wrapper + UTF-8 PUA glyphs (3 bytes/char)
        return charCount * 3 + 256;
    }

    private record EncodedFragment(Component component, String plain, int netAdvance) {
    }
}

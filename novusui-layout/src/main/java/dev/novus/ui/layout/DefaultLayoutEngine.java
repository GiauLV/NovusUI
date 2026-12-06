package dev.novus.ui.layout;

import dev.novus.ui.document.ComponentType;
import dev.novus.ui.document.UiComponent;
import dev.novus.ui.document.UiPage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Deterministic {@link LayoutEngine} supporting anchors, edge constraints, flex row/column,
 * grid layout, responsive viewport scaling, clipping bounds, scroll offsets, and z-order sorting.
 */
public final class DefaultLayoutEngine implements LayoutEngine {

    private static final float DEFAULT_PAGE_WIDTH = 1920f;
    private static final float DEFAULT_PAGE_HEIGHT = 1080f;
    private static final float DEFAULT_CHILD_WIDTH = 100f;
    private static final float DEFAULT_CHILD_HEIGHT = 40f;

    private final ScaleMode scaleMode;

    public DefaultLayoutEngine() {
        this(ScaleMode.FIT);
    }

    public DefaultLayoutEngine(ScaleMode scaleMode) {
        this.scaleMode = Objects.requireNonNull(scaleMode, "scaleMode");
    }

    public ScaleMode scaleMode() {
        return scaleMode;
    }

    @Override
    public LayoutTree compute(UiPage page, float viewportWidth, float viewportHeight) {
        Objects.requireNonNull(page, "page");
        float pageW = page.width() > 0f ? page.width() : DEFAULT_PAGE_WIDTH;
        float pageH = page.height() > 0f ? page.height() : DEFAULT_PAGE_HEIGHT;
        float vpW = viewportWidth > 0f ? viewportWidth : pageW;
        float vpH = viewportHeight > 0f ? viewportHeight : pageH;

        ViewportTransform transform = computeTransform(pageW, pageH, vpW, vpH);
        Rect viewportRect = new Rect(0f, 0f, vpW, vpH);

        if (page.root() == null) {
            return new LayoutTree(page.id(), vpW, vpH, null, Map.of(), List.of());
        }

        List<OrderedNode> collected = new ArrayList<>();
        Map<String, LayoutNode> byId = new LinkedHashMap<>();
        int[] treeCounter = new int[]{0};

        Rect designViewport = new Rect(0f, 0f, pageW, pageH);
        LayoutNode root = layoutNode(
                page.root(),
                designViewport,
                designViewport,
                true,
                0,
                true,
                transform,
                viewportRect,
                collected,
                byId,
                treeCounter
        );

        collected.sort(Comparator
                .comparingInt((OrderedNode n) -> n.node().zOrder())
                .thenComparingInt(OrderedNode::treeIndex));

        List<LayoutNode> zOrdered = new ArrayList<>(collected.size());
        for (OrderedNode entry : collected) {
            zOrdered.add(entry.node());
        }

        return new LayoutTree(page.id(), vpW, vpH, root, byId, zOrdered);
    }

    private ViewportTransform computeTransform(float pageW, float pageH, float vpW, float vpH) {
        return switch (scaleMode) {
            case FIT -> {
                float scale = Math.min(vpW / pageW, vpH / pageH);
                float ox = (vpW - pageW * scale) / 2f;
                float oy = (vpH - pageH * scale) / 2f;
                yield new ViewportTransform(ox, oy, scale, scale);
            }
            case FILL -> {
                float scale = Math.max(vpW / pageW, vpH / pageH);
                float ox = (vpW - pageW * scale) / 2f;
                float oy = (vpH - pageH * scale) / 2f;
                yield new ViewportTransform(ox, oy, scale, scale);
            }
            case STRETCH -> new ViewportTransform(0f, 0f, vpW / pageW, vpH / pageH);
            case NONE -> new ViewportTransform(0f, 0f, 1f, 1f);
        };
    }

    private LayoutNode layoutNode(
            UiComponent component,
            Rect parentContentBox,
            Rect parentClipDesign,
            boolean parentVisible,
            int inheritedZ,
            boolean isRoot,
            ViewportTransform transform,
            Rect viewportRect,
            List<OrderedNode> collected,
            Map<String, LayoutNode> byId,
            int[] treeCounter
    ) {
        int myTreeIndex = treeCounter[0]++;
        Map<String, Object> layout = component.layout();

        Rect designBounds = isRoot
                ? computeAbsoluteBox(component, parentContentBox, parentContentBox.width(), parentContentBox.height())
                : computeAbsoluteBox(component, parentContentBox, DEFAULT_CHILD_WIDTH, DEFAULT_CHILD_HEIGHT);

        return finalizeNode(
                component,
                designBounds,
                parentClipDesign,
                parentVisible,
                inheritedZ,
                myTreeIndex,
                transform,
                viewportRect,
                collected,
                byId,
                treeCounter
        );
    }

    private LayoutNode finalizeNode(
            UiComponent component,
            Rect designBounds,
            Rect parentClipDesign,
            boolean parentVisible,
            int inheritedZ,
            int myTreeIndex,
            ViewportTransform transform,
            Rect viewportRect,
            List<OrderedNode> collected,
            Map<String, LayoutNode> byId,
            int[] treeCounter
    ) {
        Map<String, Object> layout = component.layout();
        boolean selfVisible = isSelfVisible(component);
        boolean effectiveVisible = parentVisible && selfVisible;

        Object rawZ = LayoutValues.firstNonNull(layout, "zOrder", "zIndex", "z");
        int zOrder = rawZ != null ? LayoutValues.asInt(rawZ, inheritedZ) : inheritedZ;

        boolean defaultClip = component.type() == ComponentType.SCROLL_CONTAINER
                || component.type() == ComponentType.LIST_CONTAINER;
        boolean clipEnabled = LayoutValues.asBoolean(
                LayoutValues.firstNonNull(layout, "clip", "overflowHidden"),
                defaultClip
        );

        LayoutInsets padding = LayoutInsets.parse(layout, "padding");
        Rect contentBox = new Rect(
                designBounds.x() + padding.left(),
                designBounds.y() + padding.top(),
                Math.max(0f, designBounds.width() - padding.horizontal()),
                Math.max(0f, designBounds.height() - padding.vertical())
        );

        float scrollX = LayoutValues.asFloat(
                LayoutValues.firstNonNull(layout, "scrollX") != null
                        ? layout.get("scrollX")
                        : component.properties().get("scrollX"),
                0f
        );
        float scrollY = LayoutValues.asFloat(
                LayoutValues.firstNonNull(layout, "scrollY") != null
                        ? layout.get("scrollY")
                        : component.properties().get("scrollY"),
                0f
        );

        Rect childClipDesign = clipEnabled ? parentClipDesign.intersect(designBounds) : parentClipDesign;

        List<? extends UiComponent> rawChildren = component.children();
        List<LayoutNode> childNodes = new ArrayList<>(rawChildren.size());

        if (!rawChildren.isEmpty()) {
            LayoutMode mode = LayoutMode.parse(
                    LayoutValues.firstNonNull(layout, "mode", "display", "direction", "layoutMode"),
                    component.type() == ComponentType.LIST_CONTAINER ? LayoutMode.COLUMN : LayoutMode.ABSOLUTE
            );

            List<Rect> childBoxes = switch (mode) {
                case ABSOLUTE -> layoutAbsoluteChildren(rawChildren, contentBox);
                case ROW -> layoutFlexChildren(rawChildren, contentBox, layout, true);
                case COLUMN -> layoutFlexChildren(rawChildren, contentBox, layout, false);
                case GRID -> layoutGridChildren(rawChildren, contentBox, layout);
            };

            for (int i = 0; i < rawChildren.size(); i++) {
                UiComponent child = rawChildren.get(i);
                Rect childDesignBox = childBoxes.get(i);
                if (scrollX != 0f || scrollY != 0f) {
                    childDesignBox = new Rect(
                            childDesignBox.x() - scrollX,
                            childDesignBox.y() - scrollY,
                            childDesignBox.width(),
                            childDesignBox.height()
                    );
                }
                int childTreeIndex = treeCounter[0]++;
                LayoutNode childNode = finalizeNode(
                        child,
                        childDesignBox,
                        childClipDesign,
                        effectiveVisible,
                        zOrder + 1 + i,
                        childTreeIndex,
                        transform,
                        viewportRect,
                        collected,
                        byId,
                        treeCounter
                );
                childNodes.add(childNode);
            }
        }

        Rect viewportBounds = transform.apply(designBounds);
        Rect viewportClip = transform.apply(parentClipDesign).intersect(viewportRect);

        LayoutNode node = new LayoutNode(
                component.id(),
                viewportBounds,
                viewportClip,
                zOrder,
                effectiveVisible,
                childNodes
        );
        byId.put(component.id(), node);
        collected.add(new OrderedNode(node, myTreeIndex));
        return node;
    }

    private List<Rect> layoutAbsoluteChildren(List<? extends UiComponent> children, Rect contentBox) {
        List<Rect> result = new ArrayList<>(children.size());
        for (UiComponent child : children) {
            result.add(computeAbsoluteBox(child, contentBox, DEFAULT_CHILD_WIDTH, DEFAULT_CHILD_HEIGHT));
        }
        return result;
    }

    private List<Rect> layoutFlexChildren(
            List<? extends UiComponent> children,
            Rect contentBox,
            Map<String, Object> parentLayout,
            boolean horizontal
    ) {
        float gap = LayoutValues.asFloat(
                LayoutValues.firstNonNull(parentLayout, horizontal ? "columnGap" : "rowGap", "gap"),
                0f
        );
        String justify = String.valueOf(LayoutValues.firstNonNull(parentLayout, "justifyContent", "justify") != null
                ? LayoutValues.firstNonNull(parentLayout, "justifyContent", "justify")
                : "START").trim().toUpperCase();
        String align = String.valueOf(LayoutValues.firstNonNull(parentLayout, "alignItems", "align") != null
                ? LayoutValues.firstNonNull(parentLayout, "alignItems", "align")
                : "START").trim().toUpperCase();
        boolean wrap = LayoutValues.asBoolean(parentLayout.get("wrap"), false);

        int count = children.size();
        float[] widths = new float[count];
        float[] heights = new float[count];
        float[] flexGrow = new float[count];
        LayoutInsets[] margins = new LayoutInsets[count];

        float totalFlex = 0f;
        float fixedMain = 0f;
        for (int i = 0; i < count; i++) {
            UiComponent child = children.get(i);
            Map<String, Object> cl = child.layout();
            margins[i] = LayoutInsets.parse(cl, "margin");
            float w = resolveSize(cl.get("width"), contentBox.width(),
                    horizontal ? DEFAULT_CHILD_WIDTH : contentBox.width() - margins[i].horizontal(),
                    cl.get("minWidth"), cl.get("maxWidth"), contentBox.width());
            float h = resolveSize(cl.get("height"), contentBox.height(),
                    horizontal ? DEFAULT_CHILD_HEIGHT : DEFAULT_CHILD_HEIGHT,
                    cl.get("minHeight"), cl.get("maxHeight"), contentBox.height());

            if ("STRETCH".equals(align)) {
                if (horizontal && cl.get("height") == null) {
                    h = Math.max(0f, contentBox.height() - margins[i].vertical());
                } else if (!horizontal && cl.get("width") == null) {
                    w = Math.max(0f, contentBox.width() - margins[i].horizontal());
                }
            }

            widths[i] = w;
            heights[i] = h;
            flexGrow[i] = Math.max(0f, LayoutValues.asFloat(cl.get("flexGrow"), 0f));
            totalFlex += flexGrow[i];
            fixedMain += (horizontal ? w + margins[i].horizontal() : h + margins[i].vertical());
        }

        float containerMain = horizontal ? contentBox.width() : contentBox.height();
        float containerCross = horizontal ? contentBox.height() : contentBox.width();
        float totalGap = Math.max(0, count - 1) * gap;

        if (!wrap && totalFlex > 0f && containerMain > fixedMain + totalGap) {
            float extra = containerMain - fixedMain - totalGap;
            for (int i = 0; i < count; i++) {
                if (flexGrow[i] > 0f) {
                    float share = extra * (flexGrow[i] / totalFlex);
                    if (horizontal) {
                        widths[i] += share;
                    } else {
                        heights[i] += share;
                    }
                }
            }
            fixedMain = containerMain - totalGap;
        }

        List<Rect> result = new ArrayList<>(count);
        if (wrap) {
            float cursorMain = 0f;
            float cursorCross = 0f;
            float lineCrossMax = 0f;
            for (int i = 0; i < count; i++) {
                float itemMain = (horizontal ? widths[i] + margins[i].horizontal() : heights[i] + margins[i].vertical());
                float itemCross = (horizontal ? heights[i] + margins[i].vertical() : widths[i] + margins[i].horizontal());
                if (cursorMain > 0f && cursorMain + itemMain > containerMain) {
                    cursorMain = 0f;
                    cursorCross += lineCrossMax + gap;
                    lineCrossMax = 0f;
                }
                float x = contentBox.x() + (horizontal ? cursorMain : cursorCross) + margins[i].left();
                float y = contentBox.y() + (horizontal ? cursorCross : cursorMain) + margins[i].top();
                result.add(new Rect(x, y, widths[i], heights[i]));
                cursorMain += itemMain + gap;
                lineCrossMax = Math.max(lineCrossMax, itemCross);
            }
            return result;
        }

        float freeSpace = Math.max(0f, containerMain - fixedMain - totalGap);
        float startOffset = switch (justify) {
            case "CENTER" -> freeSpace / 2f;
            case "END", "FLEX_END" -> freeSpace;
            default -> 0f;
        };
        float effectiveGap = ("SPACE_BETWEEN".equals(justify) && count > 1)
                ? gap + freeSpace / (count - 1)
                : gap;

        float cursorMain = startOffset;
        for (int i = 0; i < count; i++) {
            float itemCross = horizontal ? heights[i] + margins[i].vertical() : widths[i] + margins[i].horizontal();
            float crossOffset = switch (align) {
                case "CENTER" -> (containerCross - itemCross) / 2f;
                case "END", "FLEX_END" -> containerCross - itemCross;
                default -> 0f;
            };
            float x = contentBox.x() + (horizontal ? cursorMain + margins[i].left() : crossOffset + margins[i].left());
            float y = contentBox.y() + (horizontal ? crossOffset + margins[i].top() : cursorMain + margins[i].top());
            result.add(new Rect(x, y, widths[i], heights[i]));
            cursorMain += (horizontal ? widths[i] + margins[i].horizontal() : heights[i] + margins[i].vertical()) + effectiveGap;
        }
        return result;
    }

    private List<Rect> layoutGridChildren(
            List<? extends UiComponent> children,
            Rect contentBox,
            Map<String, Object> parentLayout
    ) {
        int columns = Math.max(1, LayoutValues.asInt(parentLayout.get("columns"), 1));
        float colGap = LayoutValues.asFloat(LayoutValues.firstNonNull(parentLayout, "columnGap", "gap"), 0f);
        float rowGap = LayoutValues.asFloat(LayoutValues.firstNonNull(parentLayout, "rowGap", "gap"), 0f);
        Float fixedCellHeight = LayoutValues.asDimension(parentLayout.get("cellHeight"), contentBox.height());

        float cellWidth = Math.max(0f, (contentBox.width() - colGap * (columns - 1)) / columns);
        int count = children.size();
        List<Rect> result = new ArrayList<>(count);

        float cursorY = contentBox.y();
        for (int rowStart = 0; rowStart < count; rowStart += columns) {
            int rowEnd = Math.min(count, rowStart + columns);
            float rowHeight = fixedCellHeight != null ? fixedCellHeight : 0f;
            float[] heights = new float[rowEnd - rowStart];
            float[] widths = new float[rowEnd - rowStart];

            for (int i = rowStart; i < rowEnd; i++) {
                UiComponent child = children.get(i);
                Map<String, Object> cl = child.layout();
                float w = resolveSize(cl.get("width"), cellWidth, cellWidth,
                        cl.get("minWidth"), cl.get("maxWidth"), cellWidth);
                float h = resolveSize(cl.get("height"), contentBox.height(),
                        fixedCellHeight != null ? fixedCellHeight : DEFAULT_CHILD_HEIGHT,
                        cl.get("minHeight"), cl.get("maxHeight"), contentBox.height());
                widths[i - rowStart] = w;
                heights[i - rowStart] = h;
                if (fixedCellHeight == null) {
                    rowHeight = Math.max(rowHeight, h);
                }
            }

            for (int i = rowStart; i < rowEnd; i++) {
                int col = i - rowStart;
                float x = contentBox.x() + col * (cellWidth + colGap);
                result.add(new Rect(x, cursorY, widths[col], heights[col]));
            }
            cursorY += rowHeight + rowGap;
        }
        return result;
    }

    private Rect computeAbsoluteBox(
            UiComponent component,
            Rect parentContentBox,
            float defaultWidth,
            float defaultHeight
    ) {
        Map<String, Object> layout = component.layout();
        LayoutInsets margin = LayoutInsets.parse(layout, "margin");

        Float left = LayoutValues.asDimension(layout.get("left"), parentContentBox.width());
        Float right = LayoutValues.asDimension(layout.get("right"), parentContentBox.width());
        Float top = LayoutValues.asDimension(layout.get("top"), parentContentBox.height());
        Float bottom = LayoutValues.asDimension(layout.get("bottom"), parentContentBox.height());

        float fallbackW = (left != null && right != null)
                ? Math.max(0f, parentContentBox.width() - left - right)
                : defaultWidth;
        float fallbackH = (top != null && bottom != null)
                ? Math.max(0f, parentContentBox.height() - top - bottom)
                : defaultHeight;

        float width = resolveSize(layout.get("width"), parentContentBox.width(), fallbackW,
                layout.get("minWidth"), layout.get("maxWidth"), parentContentBox.width());
        float height = resolveSize(layout.get("height"), parentContentBox.height(), fallbackH,
                layout.get("minHeight"), layout.get("maxHeight"), parentContentBox.height());

        Anchor anchor = Anchor.parse(layout.get("anchor"), Anchor.TOP_LEFT);
        float offsetX = LayoutValues.asFloat(layout.get("x"), 0f);
        float offsetY = LayoutValues.asFloat(layout.get("y"), 0f);

        float x;
        if (left != null) {
            x = parentContentBox.x() + left + margin.left();
        } else if (right != null) {
            x = parentContentBox.x() + parentContentBox.width() - right - width - margin.right();
        } else {
            x = parentContentBox.x()
                    + (parentContentBox.width() - width) * anchor.factorX()
                    + offsetX
                    + margin.left() - margin.right();
        }

        float y;
        if (top != null) {
            y = parentContentBox.y() + top + margin.top();
        } else if (bottom != null) {
            y = parentContentBox.y() + parentContentBox.height() - bottom - height - margin.bottom();
        } else {
            y = parentContentBox.y()
                    + (parentContentBox.height() - height) * anchor.factorY()
                    + offsetY
                    + margin.top() - margin.bottom();
        }

        return new Rect(x, y, width, height);
    }

    private static float resolveSize(
            Object rawSize,
            float parentExtent,
            float fallback,
            Object rawMin,
            Object rawMax,
            float constraintBase
    ) {
        Float resolved = LayoutValues.asDimension(rawSize, parentExtent);
        float value = resolved != null ? resolved : fallback;
        Float min = LayoutValues.asDimension(rawMin, constraintBase);
        Float max = LayoutValues.asDimension(rawMax, constraintBase);
        if (min != null) {
            value = Math.max(min, value);
        }
        if (max != null) {
            value = Math.min(max, value);
        }
        return Math.max(0f, value);
    }

    private static boolean isSelfVisible(UiComponent component) {
        Object propVis = component.properties().get("visible");
        if (propVis != null) {
            return LayoutValues.asBoolean(propVis, true);
        }
        Object layoutVis = component.layout().get("visible");
        if (layoutVis != null) {
            return LayoutValues.asBoolean(layoutVis, true);
        }
        Object styleVis = component.style().get("visible");
        if (styleVis != null) {
            return LayoutValues.asBoolean(styleVis, true);
        }
        return true;
    }

    private record OrderedNode(LayoutNode node, int treeIndex) {
    }

    private record ViewportTransform(float offsetX, float offsetY, float scaleX, float scaleY) {
        Rect apply(Rect r) {
            return new Rect(
                    offsetX + r.x() * scaleX,
                    offsetY + r.y() * scaleY,
                    r.width() * scaleX,
                    r.height() * scaleY
            );
        }
    }
}

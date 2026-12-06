# NovusUI — Frozen Interface Contracts (Wave 0 / M0)

All Wave 1+ modules build against these frozen contracts. Workers must not break these signatures without coordinator approval.

---

## 1. `novusui-api` (`dev.novus.ui.api`)
- `NovusUI`: Public entry point (`open(Player, UiDocument)`, `open(Player, String pageId)`, `close(Player)`, `getSession(UUID)`, `isSessionActive(UUID)`, `getRendererName()`).
- `NovusUIProvider`: Static service locator (`get()`, `register(NovusUI)`, `unregister()`, `isRegistered()`).
- `SessionState`: `CLOSED`, `OPENING`, `ACTIVE`, `SUSPENDED`, `CLOSING`.
- `UiSession`: Per-player isolated session (`getSessionId()`, `getPlayerId()`, `getState()`, `getDocument()`, `getActivePageId()`, `navigate(String pageId)`, `suspend()`, `resume()`, `close()`).
- `UiContext`: Action execution context (`getSession()`, `getPlayerId()`, `getDocument()`, `getPageId()`, `getComponentId()`, `setState(String, Object)`, `getState(String)`).
- `UiAction`: `@FunctionalInterface void execute(UiContext context)`.

## 2. `novusui-document` (`dev.novus.ui.document`)
- `ComponentType`: `PANEL`, `TEXT`, `IMAGE`, `ITEM`, `LIST_CONTAINER`, `SCROLL_CONTAINER`, `INPUT_BOX`, `BUTTON`.
- `UiDocument`: `int schemaVersion()`, `String id()`, `Map<String, String> themeTokens()`, `List<? extends UiPage> pages()`, `Optional<? extends UiPage> page(String id)`.
- `UiPage`: `String id()`, `String title()`, `float width()`, `float height()`, `UiComponent root()`.
- `UiComponent`: `String id()`, `ComponentType type()`, `Map<String, Object> layout()`, `Map<String, Object> style()`, `Map<String, Object> properties()`, `List<String> actions()`, `List<? extends UiComponent> children()`.

## 3. `novusui-layout` (`dev.novus.ui.layout`)
- `Rect`: `record Rect(float x, float y, float width, float height)` with `contains(float px, float py)` and `intersect(Rect other)`.
- `LayoutNode`: `record LayoutNode(String componentId, Rect bounds, Rect clipBounds, int zOrder, boolean visible, List<LayoutNode> children)`.
- `LayoutTree`: `record LayoutTree(String pageId, float viewportWidth, float viewportHeight, LayoutNode root, Map<String, LayoutNode> byId, List<LayoutNode> zOrdered)` with `Optional<LayoutNode> findById(String id)`.
- `LayoutEngine`: `LayoutTree compute(UiPage page, float viewportWidth, float viewportHeight)`.

## 4. `novusui-input` (`dev.novus.ui.input`)
- `PointerState`: `record PointerState(float normX, float normY, float virtualX, float virtualY, boolean primaryDown, boolean secondaryDown, long timestampNanos)`.
- `InputEventType`: `MOVE`, `PRESS`, `RELEASE`, `SCROLL`, `KEY`, `TEXT`, `FOCUS`, `WINDOW`.
- `InputEvent`: `record InputEvent(InputEventType type, PointerState pointer, int keyCode, float scrollDelta, String text, boolean focused, long timestampNanos)`.
- `InputSource`: `String id()`, `void start(UUID playerId)`, `void stop(UUID playerId)`, `void poll(UUID playerId)`.
- `HitResult`: `record HitResult(String componentId, Rect bounds, int zOrder, float localX, float localY)`.
- `HitTester`: `Optional<HitResult> hitTest(LayoutTree layout, float virtualX, float virtualY)`.

## 5. `novusui-render-api` (`dev.novus.ui.render`)
- `RenderLayer`: `STATIC`, `DYNAMIC`, `HOVER`, `CURSOR`, `ANIMATION`.
- `RenderNode`: `sealed interface` permitting `RectNode`, `GlyphRunNode`, `SpriteNode`, `ItemNode`, `ClipNode`, `LayerNode`.
- `RenderScene`: `record RenderScene(UUID sessionId, String pageId, float viewportWidth, float viewportHeight, Map<RenderLayer, List<RenderNode>> layers)`.
- `SceneDiff`: `record SceneDiff(List<RenderNode> added, List<RenderNode> updated, List<String> removedIds)` with `boolean isEmpty()`.
- `RenderMetrics`: `record RenderMetrics(long frameCount, long lastRenderNanos, int nodeCount, int dirtyNodeCount, long packetCount, long packetBytes)`.
- `RendererBackend`: `String id()`, `void openSession(UiSession session)`, `void render(UiSession session, RenderScene scene, SceneDiff diff, PointerState pointer)`, `void closeSession(UUID sessionId)`, `RenderMetrics metrics(UUID sessionId)`.

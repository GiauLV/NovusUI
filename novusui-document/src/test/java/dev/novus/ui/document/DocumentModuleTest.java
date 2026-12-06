package dev.novus.ui.document;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentModuleTest {

    private final DocumentCodec codec = new DocumentCodec();
    private final DocumentValidator validator = new DocumentValidator();

    private DocumentModel sampleDocument() {
        ComponentModel root = ComponentModel.panel("root")
                .layout("width", 1920)
                .layout("height", 1080)
                .style("background", "token:bg_primary")
                .child(ComponentModel.text("title", "Welcome ${brand}")
                        .layout("x", 40)
                        .layout("y", 24)
                        .build())
                .child(ComponentModel.image("logo", "shop:logo")
                        .layout("width", 128)
                        .layout("height", 128)
                        .build())
                .child(ComponentModel.item("icon", "minecraft:diamond")
                        .build())
                .child(ComponentModel.listContainer("items_list")
                        .child(ComponentModel.button("buy_btn", "Buy")
                                .action("shop:buy")
                                .build())
                        .build())
                .child(ComponentModel.scrollContainer("scroll_box")
                        .child(ComponentModel.inputBox("search_input")
                                .property("placeholder", "Search...")
                                .build())
                        .build())
                .build();

        PageModel page = PageModel.builder("main")
                .title("${brand} Menu")
                .size(1920f, 1080f)
                .root(root)
                .build();

        return DocumentModel.builder("shop_ui")
                .themeToken("bg_primary", "#181A20")
                .themeToken("brand", "NovusShop")
                .page(page)
                .build();
    }

    @Test
    void jsonAndYamlRoundTripPreserveAllComponentTypes() {
        DocumentModel doc = sampleDocument();

        String json = codec.toJson(doc);
        DocumentModel fromJson = codec.fromJson(json);
        assertEquals(doc.id(), fromJson.id());
        assertEquals(doc.schemaVersion(), fromJson.schemaVersion());
        assertEquals(doc.themeTokens(), fromJson.themeTokens());
        assertEquals(doc.pages().size(), fromJson.pages().size());
        assertEquals(5, fromJson.page("main").orElseThrow().root().children().size());

        String yaml = codec.toYaml(doc);
        DocumentModel fromYaml = codec.fromYaml(yaml);
        assertEquals(fromJson.id(), fromYaml.id());
        assertEquals(fromJson.themeTokens(), fromYaml.themeTokens());
        assertEquals(ComponentType.BUTTON,
                fromYaml.page("main").orElseThrow().root().children().get(3).children().get(0).type());
    }

    @Test
    void themeTokenResolverSubstitutesDollarAndPrefixTokens() {
        DocumentModel resolved = ThemeTokenResolver.resolveDocument(sampleDocument());
        UiPage page = resolved.page("main").orElseThrow();
        assertEquals("NovusShop Menu", page.title());
        assertEquals("#181A20", page.root().style().get("background"));
        assertEquals("Welcome NovusShop", page.root().children().get(0).properties().get("text"));
    }

    @Test
    void schemaMigratorUpgradesLegacyV0AndCustomHooks() {
        String legacyJson = """
                {
                  "id": "legacy_doc",
                  "pages": [
                    {
                      "id": "home",
                      "width": 1280,
                      "height": 720,
                      "root": { "id": "root", "type": "PANEL" }
                    }
                  ]
                }
                """;
        DocumentMigrator migrator = new DocumentMigrator();
        DocumentModel migrated = codec.fromJson(legacyJson, migrator);
        assertEquals(UiDocument.CURRENT_SCHEMA_VERSION, migrated.schemaVersion());
        assertTrue(validator.validate(migrated).isValid());

        migrator.register(new SchemaMigration() {
            @Override
            public int fromVersion() {
                return 1;
            }

            @Override
            public int toVersion() {
                return 2;
            }

            @Override
            public Map<String, Object> migrate(Map<String, Object> rawDocument) {
                Map<String, Object> copy = new LinkedHashMap<>(rawDocument);
                copy.put("id", copy.get("id") + "_v2");
                return copy;
            }
        });
        Map<String, Object> v2 = migrator.migrateTo(codec.toRawMap(migrated), 2);
        assertEquals(2, v2.get("schemaVersion"));
        assertEquals("legacy_doc_v2", v2.get("id"));
    }

    @Test
    void validatorDetectsDuplicateIdsAndMissingRequiredFields() {
        DocumentModel valid = sampleDocument();
        ValidationResult ok = validator.validate(valid);
        assertTrue(ok.isValid());
        assertTrue(ok.errors().isEmpty());

        DocumentModel invalid = DocumentModel.builder("bad doc!")
                .schemaVersion(99)
                .page(PageModel.builder("p1")
                        .size(0f, 100f)
                        .root(ComponentModel.panel("dup")
                                .child(ComponentModel.image("dup", "").build())
                                .build())
                        .build())
                .build();

        ValidationResult result = validator.validate(invalid);
        assertFalse(result.isValid());
        assertTrue(result.errors().size() >= 4);
        assertFalse(result.warnings().isEmpty());
    }
}

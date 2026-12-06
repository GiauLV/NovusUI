package dev.novus.ui.document;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates {@link UiDocument} structure, schema version, stable IDs, and component properties.
 */
public final class DocumentValidator {

    private static final Pattern STABLE_ID = Pattern.compile("^[a-zA-Z0-9_.:-]+$");

    public ValidationResult validate(UiDocument document) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (document == null) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, "$", "Document must not be null"));
            return new ValidationResult(issues);
        }

        if (document.schemaVersion() <= 0) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, "$.schemaVersion",
                    "schemaVersion must be >= 1, got " + document.schemaVersion()));
        } else if (document.schemaVersion() > UiDocument.CURRENT_SCHEMA_VERSION) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, "$.schemaVersion",
                    "Unsupported future schemaVersion " + document.schemaVersion()
                            + " (current=" + UiDocument.CURRENT_SCHEMA_VERSION + ")"));
        }

        validateId(document.id(), "$.id", issues);

        if (document.pages() == null || document.pages().isEmpty()) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, "$.pages", "Document must contain at least one page"));
            return new ValidationResult(issues);
        }

        Set<String> pageIds = new HashSet<>();
        for (int i = 0; i < document.pages().size(); i++) {
            UiPage page = document.pages().get(i);
            String pagePath = "$.pages[" + i + "]";
            if (page == null) {
                issues.add(new ValidationIssue(ValidationSeverity.ERROR, pagePath, "Page must not be null"));
                continue;
            }
            validateId(page.id(), pagePath + ".id", issues);
            if (page.id() != null && !page.id().isBlank() && !pageIds.add(page.id())) {
                issues.add(new ValidationIssue(ValidationSeverity.ERROR, pagePath + ".id",
                        "Duplicate page id '" + page.id() + "'"));
            }
            if (!Float.isFinite(page.width()) || page.width() <= 0f) {
                issues.add(new ValidationIssue(ValidationSeverity.ERROR, pagePath + ".width",
                        "Page width must be positive, got " + page.width()));
            }
            if (!Float.isFinite(page.height()) || page.height() <= 0f) {
                issues.add(new ValidationIssue(ValidationSeverity.ERROR, pagePath + ".height",
                        "Page height must be positive, got " + page.height()));
            }
            if (page.root() == null) {
                issues.add(new ValidationIssue(ValidationSeverity.ERROR, pagePath + ".root",
                        "Page root component must not be null"));
            } else {
                Set<String> componentIds = new HashSet<>();
                validateComponent(page.root(), pagePath + ".root", componentIds, issues);
            }
        }

        return new ValidationResult(issues);
    }

    private void validateComponent(
            UiComponent component,
            String path,
            Set<String> seenIds,
            List<ValidationIssue> issues
    ) {
        validateId(component.id(), path + ".id", issues);
        if (component.id() != null && !component.id().isBlank() && !seenIds.add(component.id())) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, path + ".id",
                    "Duplicate component id '" + component.id() + "' within page"));
        }
        if (component.type() == null) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, path + ".type", "Component type must not be null"));
        } else {
            validateTypeSpecific(component, path, issues);
        }

        if (component.children() != null) {
            for (int i = 0; i < component.children().size(); i++) {
                UiComponent child = component.children().get(i);
                String childPath = path + ".children[" + i + "]";
                if (child == null) {
                    issues.add(new ValidationIssue(ValidationSeverity.ERROR, childPath, "Child component must not be null"));
                } else {
                    validateComponent(child, childPath, seenIds, issues);
                }
            }
        }
    }

    private void validateTypeSpecific(UiComponent component, String path, List<ValidationIssue> issues) {
        switch (component.type()) {
            case IMAGE -> {
                Object asset = component.properties().get("asset");
                if (asset == null || String.valueOf(asset).isBlank()) {
                    issues.add(new ValidationIssue(ValidationSeverity.WARNING, path + ".properties.asset",
                            "IMAGE component has no 'asset' property"));
                }
            }
            case ITEM -> {
                Object item = component.properties().get("item");
                if (item == null || String.valueOf(item).isBlank()) {
                    issues.add(new ValidationIssue(ValidationSeverity.WARNING, path + ".properties.item",
                            "ITEM component has no 'item' property"));
                }
            }
            case TEXT -> {
                Object text = component.properties().get("text");
                if (text == null) {
                    issues.add(new ValidationIssue(ValidationSeverity.WARNING, path + ".properties.text",
                            "TEXT component has no 'text' property"));
                }
            }
            default -> {
                // Other types have optional properties.
            }
        }
    }

    private static void validateId(String id, String path, List<ValidationIssue> issues) {
        if (id == null || id.isBlank()) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, path, "ID must not be blank"));
        } else if (!STABLE_ID.matcher(id).matches()) {
            issues.add(new ValidationIssue(ValidationSeverity.ERROR, path,
                    "ID '" + id + "' contains invalid characters (allowed: [a-zA-Z0-9_.:-])"));
        }
    }
}

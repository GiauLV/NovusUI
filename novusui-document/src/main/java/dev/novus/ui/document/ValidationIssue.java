package dev.novus.ui.document;

/**
 * Single validation diagnostic at a document JSON-style path.
 */
public record ValidationIssue(
        ValidationSeverity severity,
        String path,
        String message
) {
}

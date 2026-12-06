package dev.novus.ui.assets;

/**
 * Validation diagnostic produced while scanning or staging external assets.
 */
public record AssetValidationIssue(
    Severity severity,
    String path,
    String code,
    String message
) {
    public enum Severity {
        WARNING,
        ERROR
    }

    public boolean isError() {
        return severity == Severity.ERROR;
    }
}

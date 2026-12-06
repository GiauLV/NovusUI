package dev.novus.ui.document;

import java.util.List;

/**
 * Aggregated validation outcome for a {@link UiDocument}.
 */
public record ValidationResult(List<ValidationIssue> issues) {

    public ValidationResult {
        issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public boolean isValid() {
        return issues.stream().noneMatch(i -> i.severity() == ValidationSeverity.ERROR);
    }

    public List<ValidationIssue> errors() {
        return issues.stream().filter(i -> i.severity() == ValidationSeverity.ERROR).toList();
    }

    public List<ValidationIssue> warnings() {
        return issues.stream().filter(i -> i.severity() == ValidationSeverity.WARNING).toList();
    }
}

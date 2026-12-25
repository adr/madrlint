package neutra1.linter.models.enums;

public enum RegexScope {
    PARAGRAPH("paragraph"),
    HEADING("heading"),
    LIST("list"),
    LINK("link"),
    METADATA("metadata");

    private final String label;

    RegexScope(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }

    public static RegexScope fromLabel(String label) {
        for (RegexScope scope : values()) {
            if (scope.label.equals(label)) {
                return scope;
            }
        }
        throw new IllegalArgumentException("Expected 'scope' with one of: " + PARAGRAPH + ", " + HEADING + ", " + LIST + ", " + LINK + ", " + METADATA + ".");
    }
}

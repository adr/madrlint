package neutra1.linter.models.enums;

import java.util.Arrays;

public enum CountUnit {
    PARAGRAPH("paragraph"),
    FENCED_CODE_BLOCK("fencedCodeBlock");

    private final String label;

    CountUnit(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }

    public static CountUnit fromLabel(String label) {
        for (CountUnit unit : values()) {
            if (unit.label.equals(label)) {
                return unit;
            }
        }
        throw new IllegalArgumentException("Expected 'unit' with one of: " + Arrays.toString(values()) + ".");
    }
}

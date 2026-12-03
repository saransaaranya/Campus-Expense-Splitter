package splitter.model;

public enum ColorTag {
    NONE("No colour"), SAGE("Sage"), SKY("Sky"), SAND("Sand"), ROSE("Rose"), SLATE("Slate");

    private final String label;

    ColorTag(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

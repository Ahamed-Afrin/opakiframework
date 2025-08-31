package com.App.model;

public class FormattedElement {
    private String type; // e.g., "bold", "italic", "font", "color", "alignment"
    private int startIndex;
    private int endIndex;
    private String value; // e.g., "Arial", "12", "#FF0000", "center"
    private String style; // CSS style string for HTML formatting

    // Constructors
    public FormattedElement() {}

    public FormattedElement(String type, int startIndex, int endIndex, String value) {
        this.type = type;
        this.startIndex = startIndex;
        this.endIndex = endIndex;
        this.value = value;
    }

    public FormattedElement(String type, int startIndex, int endIndex, String value, String style) {
        this.type = type;
        this.startIndex = startIndex;
        this.endIndex = endIndex;
        this.value = value;
        this.style = style;
    }

    // Getters and Setters
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getStartIndex() { return startIndex; }
    public void setStartIndex(int startIndex) { this.startIndex = startIndex; }

    public int getEndIndex() { return endIndex; }
    public void setEndIndex(int endIndex) { this.endIndex = endIndex; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }

    @Override
    public String toString() {
        return "FormattedElement{" +
                "type='" + type + '\'' +
                ", startIndex=" + startIndex +
                ", endIndex=" + endIndex +
                ", value='" + value + '\'' +
                ", style='" + style + '\'' +
                '}';
    }
}
package dev.novus.ui.layout;

/**
 * Axis-aligned 2D rectangle in virtual canvas coordinates.
 */
public record Rect(float x, float y, float width, float height) {

    public boolean contains(float px, float py) {
        return px >= x && px <= (x + width) && py >= y && py <= (y + height);
    }

    public Rect intersect(Rect other) {
        if (other == null) {
            return this;
        }
        float nx = Math.max(this.x, other.x);
        float ny = Math.max(this.y, other.y);
        float nx2 = Math.min(this.x + this.width, other.x + other.width);
        float ny2 = Math.min(this.y + this.height, other.y + other.height);
        return new Rect(nx, ny, Math.max(0f, nx2 - nx), Math.max(0f, ny2 - ny));
    }
}

package dev.novus.ui.render.screen;

/**
 * Enforces per-BossBar character and packet byte budgets for POC-A.
 */
public final class BossBarBudget {

    /**
     * Default per-bar character cap, well below the 20,000-char BossBar warning threshold.
     */
    public static final int DEFAULT_MAX_CHARS_PER_BAR = 12_000;

    /**
     * Default per-bar UTF-8 byte cap for serialized BossBar title payloads.
     */
    public static final int DEFAULT_MAX_BYTES_PER_BAR = 32_768;

    private final int maxCharsPerBar;
    private final int maxBytesPerBar;

    public BossBarBudget() {
        this(DEFAULT_MAX_CHARS_PER_BAR, DEFAULT_MAX_BYTES_PER_BAR);
    }

    public BossBarBudget(int maxCharsPerBar, int maxBytesPerBar) {
        if (maxCharsPerBar <= 0) {
            throw new IllegalArgumentException("maxCharsPerBar must be > 0");
        }
        if (maxBytesPerBar <= 0) {
            throw new IllegalArgumentException("maxBytesPerBar must be > 0");
        }
        this.maxCharsPerBar = maxCharsPerBar;
        this.maxBytesPerBar = maxBytesPerBar;
    }

    public int maxCharsPerBar() {
        return maxCharsPerBar;
    }

    public int maxBytesPerBar() {
        return maxBytesPerBar;
    }

    public boolean fits(int charCount, int utf8Bytes) {
        return charCount <= maxCharsPerBar && utf8Bytes <= maxBytesPerBar;
    }
}

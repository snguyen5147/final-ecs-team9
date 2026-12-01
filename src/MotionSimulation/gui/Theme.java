package MotionSimulation.gui;

import javafx.geometry.Insets;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Design tokens for styling the GUI. These can help the app have a consistent look and feel.
 */
public final class Theme {
    // Color palettes: 50 is brightest (near white), 950 is darkest (near black).

    // Gray color palette.
    public static final Color NEUTRAL_50  = Color.web("#f0f0f0");
    public static final Color NEUTRAL_100 = Color.web("#f5f5f5");
    public static final Color NEUTRAL_200 = Color.web("#cccccc");
    public static final Color NEUTRAL_300 = Color.web("#d4d4d4");
    public static final Color NEUTRAL_400 = Color.web("#888888");
    public static final Color NEUTRAL_500 = Color.web("#737373");
    public static final Color NEUTRAL_600 = Color.web("#525252");
    public static final Color NEUTRAL_700 = Color.web("#2e2e2e");
    public static final Color NEUTRAL_800 = Color.web("#1f1f1f");
    public static final Color NEUTRAL_900 = Color.web("#141414");
    public static final Color NEUTRAL_950 = Color.web("#0a0a0a");

    // Green color palette.
    public static final Color GREEN_50  = Color.web("#ecfdf3");
    public static final Color GREEN_100 = Color.web("#d0f8e2");
    public static final Color GREEN_200 = Color.web("#a4f1c7");
    public static final Color GREEN_300 = Color.web("#6ee8a4");
    public static final Color GREEN_400 = Color.web("#3dd982");
    public static final Color GREEN_500 = Color.web("#1cbe66");
    public static final Color GREEN_600 = Color.web("#149a52");
    public static final Color GREEN_700 = Color.web("#0e7a40");
    public static final Color GREEN_800 = Color.web("#0a5c30");
    public static final Color GREEN_900 = Color.web("#04331a");
    public static final Color GREEN_950 = Color.web("#021a0b");

    // Red color palette.
    public static final Color RED_50  = Color.web("#fef2f2");
    public static final Color RED_100 = Color.web("#fee2e2");
    public static final Color RED_200 = Color.web("#fecaca");
    public static final Color RED_300 = Color.web("#fca5a5");
    public static final Color RED_400 = Color.web("#f87171");
    public static final Color RED_500 = Color.web("#ef4444");
    public static final Color RED_600 = Color.web("#dc2626");
    public static final Color RED_700 = Color.web("#b91c1c");
    public static final Color RED_800 = Color.web("#991b1b");
    public static final Color RED_900 = Color.web("#7f1d1d");
    public static final Color RED_950 = Color.web("#450a0a");

    // Yellow color palette.
    public static final Color YELLOW_50  = Color.web("#fefce8");
    public static final Color YELLOW_100 = Color.web("#fef9c3");
    public static final Color YELLOW_200 = Color.web("#fef08a");
    public static final Color YELLOW_300 = Color.web("#fde047");
    public static final Color YELLOW_400 = Color.web("#facc15");
    public static final Color YELLOW_500 = Color.web("#eab308");
    public static final Color YELLOW_600 = Color.web("#ca8a04");
    public static final Color YELLOW_700 = Color.web("#a16207");
    public static final Color YELLOW_800 = Color.web("#854d0e");
    public static final Color YELLOW_900 = Color.web("#713f12");
    public static final Color YELLOW_950 = Color.web("#422006");

    // Portland orange. The MUTCD color for the pedestrian UPRAISED HAND signal.
    public static final Color PORTLAND_ORANGE_500 = Color.web("#ff5a00");
    public static final Color PORTLAND_ORANGE_900 = Color.web("#5c2000");

    // Spacing tokens. Usually used to put space between things, e.g. between items in a list.
    public static final double SPACE_1 = 4;
    public static final double SPACE_2 = 8;
    public static final double SPACE_3 = 12;
    public static final double SPACE_4 = 16;
    public static final double SPACE_6 = 24;
    public static final double SPACE_8 = 32;

    // Padding tokens. Usually used to put space around things, e.g. around text in a button.
    public static final Insets PAD_1 = new Insets(SPACE_1);
    public static final Insets PAD_2 = new Insets(SPACE_2);
    public static final Insets PAD_3 = new Insets(SPACE_3);
    public static final Insets PAD_4 = new Insets(SPACE_4);

    // Border width tokens.
    public static final BorderWidths BORDER_SM = new BorderWidths(1);
    public static final BorderWidths BORDER_MD = new BorderWidths(2);
    public static final BorderWidths BORDER_LG = new BorderWidths(4);

    // Border radius tokens.
    public static final CornerRadii RADIUS_SM = new CornerRadii(4);
    public static final CornerRadii RADIUS_MD = new CornerRadii(8);
    public static final CornerRadii RADIUS_LG = new CornerRadii(12);

    // Monospace fonts.
    public static final Font FONT_MONO_SM = Font.font("Monospaced", FontWeight.BOLD,   11);
    public static final Font FONT_MONO_MD = Font.font("Monospaced", FontWeight.BOLD, 13);
    public static final Font FONT_MONO_LG = Font.font("Monospaced", FontWeight.BOLD,   16);

    // Optional: semantic tokens. Define semantic concepts like "primary background color" or "primary text color" by
    // aliasing the lower-level tokens below. Not necessary but can be helpful, I added a few examples just to
    // illustrate the idea, we can change them, or not use them.
    public static final Color APP_BG_COLOR = NEUTRAL_900;
    public static final Color PRIMARY_TEXT_COLOR = NEUTRAL_400;
    public static final Color SECONDARY_TEXT_COLOR = NEUTRAL_500;
}

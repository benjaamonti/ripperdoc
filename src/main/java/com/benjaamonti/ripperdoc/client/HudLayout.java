package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.RipperdocClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Where each piece of the cyberware HUD sits. A piece is tied to one of nine points of the screen
 * (a corner, an edge's middle or the center) and offset from it, so it stays put when the window
 * or the GUI scale changes. Its contents grow away from the edge it is tied to.
 */
public final class HudLayout {
    private static final int MARGIN = 2;

    public enum Anchor {
        TOP_LEFT(0, 0), TOP(1, 0), TOP_RIGHT(2, 0),
        LEFT(0, 1), CENTER(1, 1), RIGHT(2, 1),
        BOTTOM_LEFT(0, 2), BOTTOM(1, 2), BOTTOM_RIGHT(2, 2);

        /** 0 for the left (or top) edge, 1 for the middle, 2 for the right (or bottom) edge. */
        public final int horizontal;
        public final int vertical;

        Anchor(int horizontal, int vertical) {
            this.horizontal = horizontal;
            this.vertical = vertical;
        }

        public static Anchor of(int horizontal, int vertical) {
            for (Anchor anchor : values()) {
                if (anchor.horizontal == horizontal && anchor.vertical == vertical) return anchor;
            }
            return CENTER;
        }

        int point(int length, boolean vertical) {
            return (vertical ? this.vertical : horizontal) * length / 2;
        }
    }

    /** The movable pieces, with where they start and the size of the box the editor shows. */
    public enum Element {
        STATUS("status", Anchor.BOTTOM_LEFT, 6, -5, 110, 50),
        BIOMONITOR("biomonitor", Anchor.CENTER, 76, 0, 120, 100),
        NAVIGATION("navigation", Anchor.TOP_LEFT, 4, 4, 68, 90);

        public final String key;
        public final Anchor defaultAnchor;
        public final int defaultX;
        public final int defaultY;
        public final int width;
        public final int height;

        Element(String key, Anchor defaultAnchor, int defaultX, int defaultY, int width, int height) {
            this.key = key;
            this.defaultAnchor = defaultAnchor;
            this.defaultX = defaultX;
            this.defaultY = defaultY;
            this.width = width;
            this.height = height;
        }

        public Placement defaults() {
            return new Placement(true, defaultAnchor, defaultX, defaultY);
        }
    }

    public record Placement(boolean shown, Anchor anchor, int x, int y) {
        /** The editor's box for this piece: left, top. */
        public int left(Element element, int screenWidth) {
            int left = anchor.point(screenWidth, false) - anchor.point(element.width, false) + x;
            return Mth.clamp(left, 0, Math.max(0, screenWidth - element.width));
        }

        public int top(Element element, int screenHeight) {
            int top = anchor.point(screenHeight, true) - anchor.point(element.height, true) + y;
            return Mth.clamp(top, 0, Math.max(0, screenHeight - element.height));
        }

        /** The same box tied to whichever of the nine points it is now nearest. */
        public static Placement around(boolean shown, Element element, int left, int top, int screenWidth, int screenHeight) {
            int centerX = left + element.width / 2;
            int centerY = top + element.height / 2;
            int horizontal = centerX * 3 / Math.max(1, screenWidth);
            int vertical = centerY * 3 / Math.max(1, screenHeight);
            Anchor anchor = Anchor.of(Mth.clamp(horizontal, 0, 2), Mth.clamp(vertical, 0, 2));
            int x = left - anchor.point(screenWidth, false) + anchor.point(element.width, false);
            int y = top - anchor.point(screenHeight, true) + anchor.point(element.height, true);
            return new Placement(shown, anchor, x, y);
        }
    }

    /** Top-left corner for contents of the given size. */
    public record Spot(int x, int y, boolean rightAligned) {
        /** Where something narrower than the contents starts on its line. */
        public int line(int contentWidth, int lineWidth) {
            return rightAligned ? x + contentWidth - lineWidth : x;
        }
    }

    private HudLayout() {}

    public static boolean shown(Element element) {
        return !(Minecraft.getInstance().screen instanceof HudEditorScreen) && RipperdocClientConfig.hud(element).shown();
    }

    public static Spot place(Element element, int screenWidth, int screenHeight, int contentWidth, int contentHeight) {
        Placement placement = RipperdocClientConfig.hud(element);
        int left = placement.left(element, screenWidth);
        int top = placement.top(element, screenHeight);
        Anchor anchor = placement.anchor();
        boolean right = anchor.horizontal == 2;
        int x = right ? left + element.width - contentWidth : left;
        int y = switch (anchor.vertical) {
            case 0 -> top;
            case 1 -> top + (element.height - contentHeight) / 2;
            default -> top + element.height - contentHeight;
        };
        x = Mth.clamp(x, MARGIN, Math.max(MARGIN, screenWidth - contentWidth - MARGIN));
        y = Mth.clamp(y, MARGIN, Math.max(MARGIN, screenHeight - contentHeight - MARGIN));
        return new Spot(x, y, right);
    }
}

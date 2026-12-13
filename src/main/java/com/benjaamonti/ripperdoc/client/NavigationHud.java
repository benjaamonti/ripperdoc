package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * The navigation chip's minimap: the ground around the player seen from above, north up, one pixel
 * per block, with coordinates and heading underneath.
 */
public final class NavigationHud {
    public static final int SIZE = 64;
    private static final int REFRESH_TICKS = 10;
    /** How far down to look for a floor under a ceiling, as in the Nether. */
    private static final int CAVE_DEPTH = 24;
    private static final ResourceLocation TEXTURE_ID = Ripperdoc.id("dynamic/navigation_map");
    private static final int FRAME = 0xFF30C0E0;
    private static final int BACKGROUND = 0xFF06090C;
    private static final int TEXT = 0xFF80E0F0;

    @Nullable
    private static DynamicTexture texture;
    private static int cooldown;
    private static boolean shown;

    private NavigationHud() {}

    static void tick(Player player) {
        shown = Implants.isActive(player, ModItems.NAVIGATION_CHIP);
        if (!shown || --cooldown > 0) return;
        cooldown = REFRESH_TICKS;
        if (texture == null) {
            //? if >=26.3 {
            /*texture = new DynamicTexture("ripperdoc navigation map", SIZE, SIZE, false);
            *///?} else {
            texture = new DynamicTexture(SIZE, SIZE, false);
            //?}
            Minecraft.getInstance().getTextureManager().register(TEXTURE_ID, texture);
        }
        draw(player.level(), player.blockPosition(), texture.getPixels());
        texture.upload();
    }

    static void clear() {
        shown = false;
        cooldown = 0;
    }

    /** Paints the area around a position into the image, in the color order NativeImage takes. */
    static void draw(Level level, BlockPos center, NativeImage image) {
        boolean ceiling = level.dimensionType().hasCeiling();
        int half = SIZE / 2;
        int[] previousHeights = new int[SIZE];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dz = 0; dz < SIZE; dz++) {
            for (int dx = 0; dx < SIZE; dx++) {
                int x = center.getX() - half + dx;
                int z = center.getZ() - half + dz;
                int color = 0xFF000000;
                int height = Integer.MIN_VALUE;
                if (level.hasChunk(x >> 4, z >> 4)) {
                    int y = ceiling ? floorBelow(level, pos, x, center.getY() + 1, z)
                            : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    if (y > level.getMinBuildHeight()) {
                        pos.set(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        MapColor map = state.getMapColor(level, pos);
                        if (map != MapColor.NONE) {
                            int north = dz == 0 ? y : previousHeights[dx];
                            MapColor.Brightness shade = y > north ? MapColor.Brightness.HIGH
                                    : y < north ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                            //? if >=26.3 {
                            /*color = map.calculateARGBColor(shade);
                            *///?} else {
                            color = map.calculateRGBColor(shade);
                            //?}
                            height = y;
                        }
                    }
                }
                previousHeights[dx] = height == Integer.MIN_VALUE ? previousHeights[dx] : height;
                //? if >=26.3 {
                /*image.setPixel(dx, dz, color);
                *///?} else {
                image.setPixelRGBA(dx, dz, color);
                //?}
            }
        }
    }

    private static int floorBelow(Level level, BlockPos.MutableBlockPos pos, int x, int top, int z) {
        for (int y = top; y > top - CAVE_DEPTH && y > level.getMinBuildHeight(); y--) {
            pos.set(x, y, z);
            if (!level.getBlockState(pos).isAir()) return y;
        }
        return level.getMinBuildHeight();
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (!shown || texture == null || player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()
                || !HudLayout.shown(HudLayout.Element.NAVIGATION)) return;

        BlockPos at = player.blockPosition();
        Component position = Component.translatable("ripperdoc.navigation.position", at.getX(), at.getY(), at.getZ());
        Component heading = Component.translatable("ripperdoc.navigation.heading",
                Component.translatable("ripperdoc.navigation." + player.getDirection().getSerializedName()));
        int width = Math.max(SIZE + 4, Math.max(mc.font.width(position), mc.font.width(heading)));
        HudLayout.Spot spot = HudLayout.place(HudLayout.Element.NAVIGATION, graphics.guiWidth(), graphics.guiHeight(), width, SIZE + 26);
        int x = spot.line(width, SIZE + 4) + 2;
        int y = spot.y() + 2;
        graphics.fill(x - 2, y - 2, x + SIZE + 2, y + SIZE + 2, FRAME);
        graphics.fill(x - 1, y - 1, x + SIZE + 1, y + SIZE + 1, BACKGROUND);
        graphics.blit(TEXTURE_ID, x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);

        // The player, an arrow pointing where they face.
        var pose = graphics.pose();
        //? if >=26.3 {
        /*pose.pushMatrix();
        pose.translate(x + SIZE / 2f, y + SIZE / 2f);
        pose.rotate((float) Math.toRadians(player.getYRot() + 180f));
        *///?} else {
        pose.pushPose();
        pose.translate(x + SIZE / 2f, y + SIZE / 2f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(player.getYRot() + 180f));
        //?}
        graphics.fill(-1, -3, 1, 3, 0xFFFFFFFF);
        graphics.fill(-2, -1, 2, 1, 0xFFFFFFFF);
        graphics.fill(-1, -4, 1, -3, 0xFFFF4040);
        //? if >=26.3 {
        /*pose.popMatrix();
        *///?} else {
        pose.popPose();
        //?}

        graphics.drawString(mc.font, "N", x + SIZE / 2 - 2, y + 1, 0xFFFFFFFF, true);
        graphics.drawString(mc.font, position, spot.line(width, mc.font.width(position)), y + SIZE + 5, TEXT, true);
        graphics.drawString(mc.font, heading, spot.line(width, mc.font.width(heading)), y + SIZE + 15, TEXT, true);
    }
}

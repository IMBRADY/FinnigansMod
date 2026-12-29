package net.finnigan.tommemod.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.block.entity.MonolithBlockEntity;
import net.finnigan.tommemod.capability.reputation.ReputationTier;
import net.finnigan.tommemod.client.ClientReputationHud;
import net.finnigan.tommemod.config.ModConfig;
import net.finnigan.tommemod.menu.MonolithMenu;
import net.finnigan.tommemod.network.ModNetwork;
import net.finnigan.tommemod.network.packet.MonolithUpgradePacket;
import net.finnigan.tommemod.network.packet.SurveyBuildingsPacket;
import net.finnigan.tommemod.network.packet.UnlockVillageNodePacket;
import net.finnigan.tommemod.village.VillageMorale;
import net.finnigan.tommemod.village.VillageUpgradeTree;
import net.finnigan.tommemod.village.VillageTier;
import net.finnigan.tommemod.village.VillageUpgrade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fully custom Monolith GUI: two tabs (Tactical Minimap - with Defensive Metrics folded into its
 * bottom - and Village Upgrades) over live data mirrored from MonolithBlockEntity. Panel chrome is
 * hand-drawn (fill/outline) rather than a texture, since no art asset exists for this yet.
 *
 * The minimap's terrain is rendered into a cached GPU texture that's only rebuilt on the same
 * throttle as the server's data refresh (or immediately on a zoom change), and drawn with a single
 * blit per frame - issuing one guiGraphics.fill() call per terrain/perimeter pixel every frame
 * (the original approach) is what locked the game at ~5 FPS while the screen was open.
 */
public class MonolithScreen extends AbstractContainerScreen<MonolithMenu> {

    private static final ResourceLocation VILLAGER_FACE =
            new ResourceLocation(TommeMod.MOD_ID, "textures/gui/villager_face.png");
    private static final ResourceLocation IRON_GOLEM_FACE =
            new ResourceLocation(TommeMod.MOD_ID, "textures/gui/iron_golem_face.png");
    private static final ResourceLocation ELDER_FACE =
            new ResourceLocation(TommeMod.MOD_ID, "textures/gui/elder_face.png");
    private static final ResourceLocation WARRIOR_FACE =
            new ResourceLocation(TommeMod.MOD_ID, "textures/gui/warrior_face.png");
    private static final ResourceLocation TERRAIN_TEXTURE_LOCATION =
            new ResourceLocation(TommeMod.MOD_ID, "dynamic/monolith_minimap");

    private enum Tab { MINIMAP, TIER, UPGRADES, BUILDINGS }

    private static final int BUILDING_ROW_HEIGHT = 22;

    // Canvas stays a fixed pixel size regardless of zoom; zoom instead changes how many world
    // blocks that fixed canvas represents (see computePixelsPerBlock).
    private static final int CANVAS_RADIUS = 63;
    private static final int CANVAS_SIZE = CANVAS_RADIUS * 2 + 1;
    private static final int MIN_EFFECTIVE_RADIUS = 8;
    private static final int MAX_EFFECTIVE_RADIUS = 1024;

    private static final float MIN_ZOOM = 0.2F;
    private static final float MAX_ZOOM = 3.0F;
    private static final float ZOOM_STEP = 0.2F;

    private Tab activeTab = Tab.MINIMAP;
    /** The tier the Tier tab is showing; -1 until first opened, when it jumps to the next tier to buy. */
    private int viewedTier = -1;
    private final Button[] tierButtons = new Button[VillageTier.MAX];
    private Button tierUpgradeButton;
    // Upgrade tree
    private static final int TREE_NODE = 20;
    private static final int TREE_GRID_X = 28;
    private static final int TREE_GRID_Y = 30;
    private static final int TREE_TOP = 26;
    private static final int TREE_HEIGHT = 168;
    private Button treeUnlockButton;
    @javax.annotation.Nullable
    private String selectedNode;
    private int treePanY;
    private Button surveyButton;
    private int buildingScroll;
    private float zoom = 1.0F;

    private DynamicTexture terrainTexture;
    private long lastTerrainScanGameTime = Long.MIN_VALUE;
    private float lastScannedZoom = Float.NaN;

    public MonolithScreen(MonolithMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 240;
        // Tall enough for the upgrade tree with its detail lines under it; the other tabs have room
        // to spare inside that.
        this.imageHeight = 276;
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // No player-inventory area on this screen; all labelling is drawn by the tabs themselves.
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        this.addRenderableWidget(Button.builder(Component.literal("Map"), b -> activeTab = Tab.MINIMAP)
                .bounds(x + 6, y + 6, 60, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("Tier"), b -> activeTab = Tab.TIER)
                .bounds(x + 68, y + 6, 48, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("Upgrades"), b -> activeTab = Tab.UPGRADES)
                .bounds(x + 118, y + 6, 56, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("Buildings"), b -> activeTab = Tab.BUILDINGS)
                .bounds(x + 176, y + 6, 58, 16).build());
        surveyButton = this.addRenderableWidget(Button.builder(Component.literal("Check buildings"),
                        b -> ModNetwork.CHANNEL.sendToServer(new SurveyBuildingsPacket(menu.getBlockEntity().getBlockPos())))
                .bounds(x + imageWidth - 110, y + imageHeight - 24, 100, 16).build());

        for (int i = 0; i < VillageTier.MAX; i++) {
            int tier = i + 1;
            tierButtons[i] = this.addRenderableWidget(Button.builder(Component.literal("Tier " + roman(tier)), b -> viewedTier = tier)
                    .bounds(x + 10 + i * 74, y + 46, 70, 16).build());
        }
        tierUpgradeButton = this.addRenderableWidget(Button.builder(Component.literal("Upgrade"), b -> onUpgradeClicked(VillageUpgrade.VILLAGE_TIER))
                .bounds(x + imageWidth - 90, y + imageHeight - 24, 80, 16).build());

        treeUnlockButton = this.addRenderableWidget(Button.builder(Component.literal("Unlock"), b -> {
                    if (selectedNode != null) ModNetwork.CHANNEL.sendToServer(new UnlockVillageNodePacket(menu.getBlockEntity().getBlockPos(), selectedNode));
                }).bounds(x + imageWidth - 70, y + imageHeight - 22, 60, 16).build());
    }

    @Override
    public void removed() {
        super.removed();
        if (terrainTexture != null) {
            Minecraft.getInstance().getTextureManager().release(TERRAIN_TEXTURE_LOCATION);
            terrainTexture = null;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (activeTab == Tab.MINIMAP) {
            zoom = Mth.clamp((float) (zoom + delta * ZOOM_STEP), MIN_ZOOM, MAX_ZOOM);
            return true;
        }
        if (activeTab == Tab.BUILDINGS) {
            buildingScroll = Math.max(0, buildingScroll - (int) Math.signum(delta));
            return true;
        }
        if (activeTab == Tab.UPGRADES) {
            treePanY = Mth.clamp(treePanY + (int) Math.signum(delta) * 12, -120, 0);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeTab == Tab.UPGRADES && button == 0) {
            VillageUpgradeTree.Node hit = treeNodeAt(mouseX, mouseY);
            if (hit != null) {
                selectedNode = hit.id();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void onUpgradeClicked(VillageUpgrade upgrade) {
        MonolithBlockEntity be = menu.getBlockEntity();
        if (!be.hasVillage()) return;
        if (be.getUpgradeLevel(upgrade) >= upgrade.maxLevel()) return;
        ModNetwork.CHANNEL.sendToServer(new MonolithUpgradePacket(be.getBlockPos(), upgrade));
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        guiGraphics.fill(x, y, x + imageWidth, y + imageHeight, 0xE0202020);
        guiGraphics.renderOutline(x, y, imageWidth, imageHeight, 0xFF808080);
        guiGraphics.fill(x, y + 26, x + imageWidth, y + 27, 0xFF808080);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        MonolithBlockEntity be = menu.getBlockEntity();
        int currentTier = be.getUpgradeLevel(VillageUpgrade.VILLAGE_TIER);
        if (viewedTier < 1) viewedTier = Math.min(currentTier + 1, VillageTier.MAX);
        for (int i = 0; i < tierButtons.length; i++) {
            tierButtons[i].visible = activeTab == Tab.TIER && be.hasVillage();
            tierButtons[i].active = viewedTier != i + 1;
        }
        ReputationTier tierRequired = VillageTier.reputationRequiredFor(viewedTier);
        tierUpgradeButton.visible = activeTab == Tab.TIER && be.hasVillage() && viewedTier == currentTier + 1
                && (tierRequired == null || meetsStanding(tierRequired));
        tierUpgradeButton.setMessage(Component.literal("Unlock Tier " + roman(viewedTier)));

        VillageUpgradeTree.Node chosen = selectedNode != null ? VillageUpgradeTree.node(selectedNode) : null;
        treeUnlockButton.visible = activeTab == Tab.UPGRADES && be.hasVillage() && chosen != null
                && !chosen.placeholder() && !be.ownsNode(chosen.id());
        treeUnlockButton.active = chosen != null && parentsOwned(be, chosen) && be.getKnowledge() >= chosen.knowledge();
        surveyButton.visible = activeTab == Tab.BUILDINGS && be.hasVillage();
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int x = leftPos;
        int y = topPos + 30;

        if (!be.hasVillage()) {
            guiGraphics.drawCenteredString(font, "Not part of an established village",
                    leftPos + imageWidth / 2, y + 20, 0xFFAAAAAA);
            this.renderTooltip(guiGraphics, mouseX, mouseY);
            return;
        }

        switch (activeTab) {
            case MINIMAP -> renderMinimapTab(guiGraphics, be, x, y);
            case TIER -> renderTierTab(guiGraphics, be, x, y);
            case UPGRADES -> renderTreeTab(guiGraphics, be, x, y, mouseX, mouseY);
            case BUILDINGS -> renderBuildingsTab(guiGraphics, be, x, y);
        }

        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    // ---- Tactical Minimap (+ Defensive Metrics folded into the bottom) ----

    /** How many screen pixels one world block occupies at the current zoom - <1 when zoomed out
     * (each pixel covers multiple blocks), >1 when zoomed in. */
    private double computePixelsPerBlock() {
        // Observatories widen the map (see MonolithBlockEntity#getMapRadius).
        int baseRadius = Math.min(menu.getBlockEntity().getMapRadius(), MAX_EFFECTIVE_RADIUS);
        int effectiveRadius = Mth.clamp(Math.round(baseRadius / zoom), MIN_EFFECTIVE_RADIUS, MAX_EFFECTIVE_RADIUS);
        return (double) CANVAS_SIZE / (effectiveRadius * 2 + 1);
    }

    private void renderMinimapTab(GuiGraphics guiGraphics, MonolithBlockEntity be, int x, int y) {
        refreshTerrainTextureIfDue(be);

        double pixelsPerBlock = computePixelsPerBlock();
        int mapX = x + (imageWidth - CANVAS_SIZE) / 2;
        int mapY = y;

        if (terrainTexture != null) {
            guiGraphics.blit(TERRAIN_TEXTURE_LOCATION, mapX, mapY, 0, 0, CANVAS_SIZE, CANVAS_SIZE, CANVAS_SIZE, CANVAS_SIZE);
        }

        // Monolith's own position, dead center regardless of zoom
        guiGraphics.fill(mapX + CANVAS_RADIUS - 1, mapY + CANVAS_RADIUS - 1, mapX + CANVAS_RADIUS + 2, mapY + CANVAS_RADIUS + 2, 0xFFFFFFFF);

        for (MonolithBlockEntity.Marker marker : be.getMarkers()) {
            int mx = mapX + CANVAS_RADIUS + (int) Math.round(marker.dx() * pixelsPerBlock) - 4;
            int mz = mapY + CANVAS_RADIUS + (int) Math.round(marker.dz() * pixelsPerBlock) - 4;
            if (mx < mapX || mz < mapY || mx > mapX + CANVAS_SIZE - 8 || mz > mapY + CANVAS_SIZE - 8) continue;
            ResourceLocation icon = switch (marker.type()) {
                case IRON_GOLEM -> IRON_GOLEM_FACE;
                case ELDER -> ELDER_FACE;
                case WARRIOR -> WARRIOR_FACE;
                default -> VILLAGER_FACE;
            };
            guiGraphics.blit(icon, mx, mz, 0, 0, 8, 8, 8, 8);
        }

        int infoY = mapY + CANVAS_SIZE + 8;
        int iconX = x + 10;
        int textX = iconX + 10;
        guiGraphics.blit(IRON_GOLEM_FACE, iconX, infoY - 1, 0, 0, 8, 8, 8, 8);
        guiGraphics.drawString(font, "Iron Golems: " + be.getIronGolemCount(), textX, infoY, 0xFFFFFFFF);
        guiGraphics.blit(VILLAGER_FACE, iconX, infoY + 11, 0, 0, 8, 8, 8, 8);
        guiGraphics.drawString(font, "Warriors: " + be.getActiveWarriorCount() + "  (" + be.getRangedWarriors() + " ranged, "
                + be.getMeleeWarriors() + " melee)", textX, infoY + 12, 0xFFFFFFFF);
        guiGraphics.blit(VILLAGER_FACE, iconX, infoY + 23, 0, 0, 8, 8, 8, 8);
        guiGraphics.drawString(font, "Total Population: " + be.getTotalPopulation(), textX, infoY + 24, 0xFFFFFFFF);
        guiGraphics.renderFakeItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD), iconX - 4, infoY + 32);
        guiGraphics.drawString(font, "Wealth: " + be.getWealth() + " emeralds", textX + 4, infoY + 36, 0xFFFFD27F);
        double morale = be.getMorale();
        int moraleColor = morale >= 60 ? 0xFF55FF55 : morale > 40 ? 0xFFFFFFFF : morale > VillageMorale.SKIP_WORK_BELOW ? 0xFFFFAA00 : 0xFFFF5555;
        guiGraphics.drawString(font, "Morale: " + Math.round(morale) + "/100 (" + VillageMorale.describe(morale) + ")",
                textX + 4, infoY + 48, moraleColor);
        moraleBar(guiGraphics, x + imageWidth - 70, infoY + 49, 58, morale, moraleColor);
        guiGraphics.drawString(font, "Knowledge: " + be.getKnowledge() + (be.hasLibrary() ? "" : "  (no Library)"),
                textX + 4, infoY + 60, be.hasLibrary() ? 0xFF8EC9FF : 0xFF888888);
        if (be.getObservatoryCount() > 0) {
            guiGraphics.drawString(font, "Observatories: " + be.getObservatoryCount() + " (map radius " + be.getMapRadius() + ")",
                    textX + 4, infoY + 72, 0xFF55FF55);
        }
    }

    private static void moraleBar(GuiGraphics g, int x, int y, int width, double morale, int color) {
        g.fill(x, y, x + width, y + 5, 0xFF2A3440);
        g.fill(x, y, x + (int) Math.round(width * morale / 100.0), y + 5, color);
        int mid = x + width / 2;
        g.fill(mid, y - 1, mid + 1, y + 6, 0xFF888888);
    }

    /**
     * Rebuilds the cached terrain texture at most once per MONOLITH_REFRESH_INTERVAL_TICKS (or
     * immediately on a zoom change) - this is the only place that touches individual pixels; every
     * render() call after that just blits the already-uploaded GPU texture once.
     */
    private void refreshTerrainTextureIfDue(MonolithBlockEntity be) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        long now = level.getGameTime();
        boolean zoomChanged = zoom != lastScannedZoom;
        if (!zoomChanged && now - lastTerrainScanGameTime < ModConfig.MONOLITH_REFRESH_INTERVAL_TICKS.get()) {
            return;
        }
        lastTerrainScanGameTime = now;
        lastScannedZoom = zoom;

        double pixelsPerBlock = computePixelsPerBlock();
        int sampleSpan = Mth.clamp((int) Math.round(1.0 / pixelsPerBlock), 1, 2);
        BlockPos self = be.getBlockPos();

        // Pass 1: surface height per canvas pixel, needed up-front so shading can compare each
        // pixel to its north neighbor - this height-difference shading (not flat block color) is
        // what gives a real vanilla map its sense of terrain contour.
        int[] heights = new int[CANVAS_SIZE * CANVAS_SIZE];
        for (int pz = 0; pz < CANVAS_SIZE; pz++) {
            for (int px = 0; px < CANVAS_SIZE; px++) {
                int worldX = self.getX() + (int) Math.round((px - CANVAS_RADIUS) / pixelsPerBlock);
                int worldZ = self.getZ() + (int) Math.round((pz - CANVAS_RADIUS) / pixelsPerBlock);
                heights[px + pz * CANVAS_SIZE] = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1;
            }
        }

        // Pass 2: base terrain color + height/fluid-depth shading + a fixed dither pattern - real
        // vanilla maps use this exact combination (see MapItemSavedData#update) to avoid looking
        // like flat single-tone blocks even on level ground.
        int[] colorsNative = new int[CANVAS_SIZE * CANVAS_SIZE];
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int pz = 0; pz < CANVAS_SIZE; pz++) {
            int worldZ = self.getZ() + (int) Math.round((pz - CANVAS_RADIUS) / pixelsPerBlock);
            for (int px = 0; px < CANVAS_SIZE; px++) {
                int worldX = self.getX() + (int) Math.round((px - CANVAS_RADIUS) / pixelsPerBlock);
                int idx = px + pz * CANVAS_SIZE;
                int surfaceY = heights[idx];

                BlockPos surfacePos = new BlockPos(worldX, surfaceY, worldZ);
                var state = level.getBlockState(surfacePos);
                MapColor mapColor = state.getMapColor(level, surfacePos);

                int fluidDepth = 0;
                if (!state.getFluidState().isEmpty()) {
                    probe.set(worldX, surfaceY, worldZ);
                    while (fluidDepth < 32) {
                        probe.move(0, -1, 0);
                        if (level.getBlockState(probe).getFluidState().isEmpty()) break;
                        fluidDepth++;
                    }
                }

                int northHeight = pz > 0 ? heights[px + (pz - 1) * CANVAS_SIZE] : surfaceY;
                double heightScore = (surfaceY - northHeight) * 4.0 / (sampleSpan + 4);
                double fluidScore = -Math.min(fluidDepth, 10) * 0.1;
                double dither = (((px + pz) & 1) - 0.5) * 0.4;
                double shade = heightScore + fluidScore + dither;

                MapColor.Brightness brightness = shade > 0.6 ? MapColor.Brightness.HIGH
                        : shade < -0.6 ? MapColor.Brightness.LOW
                        : MapColor.Brightness.NORMAL;

                colorsNative[idx] = mapColor.calculateRGBColor(brightness);
            }
        }

        bakePoiBoundary(be, colorsNative, pixelsPerBlock);
        uploadTerrainTexture(colorsNative);
    }

    /**
     * A village's true footprint is the union of every claimed POI's small coverage radius (see
     * VillageManager#resolveVillage), not one big circumscribing circle - tracing the boundary of
     * that union (only where "inside" meets "outside") gives an outline that's actually centered
     * on and sized to the real village, and is irregular/non-circular for sprawling villages.
     */
    private void bakePoiBoundary(MonolithBlockEntity be, int[] colorsNative, double pixelsPerBlock) {
        // Walled: the walls are drawn in stone grey, and the edge of the ground they enclose in green.
        if (be.getOutlineColumns().length > 0) {
            plotColumns(be.getWallColumns(), colorsNative, pixelsPerBlock, 0xFF8C8C8C);
            plotColumns(be.getOutlineColumns(), colorsNative, pixelsPerBlock, 0xFF00FF00);
            return;
        }
        List<MonolithBlockEntity.PoiPoint> pois = be.getPoiPoints();
        if (pois.isEmpty()) return;

        double linkRadiusPixels = ModConfig.POI_LINK_RADIUS.get() * pixelsPerBlock;
        double radiusSq = linkRadiusPixels * linkRadiusPixels;
        boolean[] inside = new boolean[CANVAS_SIZE * CANVAS_SIZE];

        for (MonolithBlockEntity.PoiPoint poi : pois) {
            double centerPx = CANVAS_RADIUS + poi.dx() * pixelsPerBlock;
            double centerPz = CANVAS_RADIUS + poi.dz() * pixelsPerBlock;
            int minPx = Math.max(0, (int) Math.floor(centerPx - linkRadiusPixels));
            int maxPx = Math.min(CANVAS_SIZE - 1, (int) Math.ceil(centerPx + linkRadiusPixels));
            int minPz = Math.max(0, (int) Math.floor(centerPz - linkRadiusPixels));
            int maxPz = Math.min(CANVAS_SIZE - 1, (int) Math.ceil(centerPz + linkRadiusPixels));

            for (int pz = minPz; pz <= maxPz; pz++) {
                double dz = pz - centerPz;
                for (int px = minPx; px <= maxPx; px++) {
                    double dx = px - centerPx;
                    if (dx * dx + dz * dz <= radiusSq) {
                        inside[px + pz * CANVAS_SIZE] = true;
                    }
                }
            }
        }

        for (int pz = 0; pz < CANVAS_SIZE; pz++) {
            for (int px = 0; px < CANVAS_SIZE; px++) {
                int idx = px + pz * CANVAS_SIZE;
                if (!inside[idx]) continue;

                boolean edge = (px > 0 && !inside[idx - 1])
                        || (px < CANVAS_SIZE - 1 && !inside[idx + 1])
                        || (pz > 0 && !inside[idx - CANVAS_SIZE])
                        || (pz < CANVAS_SIZE - 1 && !inside[idx + CANVAS_SIZE]);

                if (edge) colorsNative[idx] = 0xFF00FF00;
            }
        }
    }

    private static void plotColumns(int[] columns, int[] colorsNative, double pixelsPerBlock, int color) {
        for (int packed : columns) {
            int px = CANVAS_RADIUS + (int) Math.round(MonolithBlockEntity.unpackDx(packed) * pixelsPerBlock);
            int pz = CANVAS_RADIUS + (int) Math.round(MonolithBlockEntity.unpackDz(packed) * pixelsPerBlock);
            if (px < 0 || pz < 0 || px >= CANVAS_SIZE || pz >= CANVAS_SIZE) continue;
            colorsNative[px + pz * CANVAS_SIZE] = color;
        }
    }

    private void uploadTerrainTexture(int[] colorsNative) {
        if (terrainTexture == null) {
            terrainTexture = new DynamicTexture(new NativeImage(NativeImage.Format.RGBA, CANVAS_SIZE, CANVAS_SIZE, false));
            Minecraft.getInstance().getTextureManager().register(TERRAIN_TEXTURE_LOCATION, terrainTexture);
        }

        NativeImage image = terrainTexture.getPixels();
        for (int pz = 0; pz < CANVAS_SIZE; pz++) {
            for (int px = 0; px < CANVAS_SIZE; px++) {
                // MapColor#calculateRGBColor already packs bytes as 0xAABBGGRR - NativeImage's
                // own native pixel format - so this goes in as-is. (Confirmed by decompiling
                // MapColor.class: it builds the int as alpha | b<<16 | g<<8 | r, not standard
                // ARGB. An earlier version of this code additionally "converted" ARGB->ABGR here,
                // which flipped the already-correct R and B channels - that was the bug behind
                // water rendering red and grass rendering blue.)
                image.setPixelRGBA(px, pz, colorsNative[px + pz * CANVAS_SIZE]);
            }
        }
        terrainTexture.upload();
    }

    // ---- Village Tier ----

    /**
     * The tier ladder: current tier at the top, a button per tier, and the chosen tier's perks one per
     * line. Whether it is already unlocked, the next to buy (with its price and standing requirement),
     * or further off is shown beside its name.
     */
    private void renderTierTab(GuiGraphics g, MonolithBlockEntity be, int x, int y) {
        int current = be.getUpgradeLevel(VillageUpgrade.VILLAGE_TIER);
        g.drawString(font, "Village Tier", x + 10, y + 2, 0xFFFFD27F);
        String now = current == 0 ? "None yet" : "Tier " + roman(current) + " of " + roman(VillageTier.MAX);
        g.drawString(font, now, x + imageWidth - 10 - font.width(now), y + 2, 0xFFFFFFFF);

        int tier = viewedTier;
        int top = y + 38;
        g.fill(x + 8, top, x + imageWidth - 8, y + imageHeight - 60, 0x40000000);
        String status;
        int statusColor;
        if (tier <= current) {
            status = "\u2714 Unlocked";
            statusColor = 0xFF55FF55;
        } else if (tier == current + 1) {
            status = "Next";
            statusColor = 0xFFFFAA00;
        } else {
            status = "Unlock Tier " + roman(tier - 1) + " first";
            statusColor = 0xFF888888;
        }
        g.drawString(font, "Tier " + roman(tier), x + 14, top + 5, 0xFFFFFFFF);
        g.drawString(font, status, x + imageWidth - 14 - font.width(status), top + 5, statusColor);

        int lineY = top + 20;
        int textX = x + 34;
        int textWidth = imageWidth - 34 - 14;
        boolean owned = tier <= current;
        for (VillageTier.Perk perk : VillageTier.perks(tier)) {
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(perk.text()), textWidth);
            int blockHeight = Math.max(18, lines.size() * 10 + 2);
            g.renderItem(new net.minecraft.world.item.ItemStack(perk.icon()), x + 14, lineY + (blockHeight - 16) / 2);
            for (int i = 0; i < lines.size(); i++) {
                g.drawString(font, lines.get(i), textX, lineY + (blockHeight - lines.size() * 10) / 2 + i * 10 + 1,
                        owned ? 0xFFE6F0E6 : 0xFFAAAAAA);
            }
            lineY += blockHeight + 2;
        }

        int footY = y + imageHeight - 54;
        if (current >= VillageTier.MAX && tier == current) {
            g.drawString(font, "Highest tier reached", x + 10, footY, 0xFFFFAA00);
        } else if (tier == current + 1) {
            ReputationTier required = VillageTier.reputationRequiredFor(tier);
            if (required != null) {
                boolean ok = meetsStanding(required);
                g.drawString(font, (ok ? "\u2714 " : "\u2716 ") + "Requires " + titleCase(required.name()) + " standing",
                        x + 10, footY, ok ? 0xFF55FF55 : 0xFFFF5555);
            }
            int knowledge = VillageUpgradeTree.knowledgeForTier(tier);
            g.drawString(font, "Cost: " + VillageUpgrade.VILLAGE_TIER.costOfNextLevel(current) + " emeralds + " + knowledge + " knowledge",
                    x + 10, footY + 11, be.getKnowledge() >= knowledge ? 0xFFFFFFFF : 0xFFFF5555);
        }
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> String.valueOf(n);
        };
    }

    // ---- Buildings ----

    /**
     * Every finished building in the village and whether it is doing its job - standing buildings
     * with a purpose in green, ones knocked down below the line in red. "Check buildings" finds any
     * standing building the village has no record of (one finished before buildings were tracked).
     */
    private void renderBuildingsTab(GuiGraphics g, MonolithBlockEntity be, int x, int y) {
        List<MonolithBlockEntity.BuildingEntry> all = be.getBuildings();
        g.drawString(font, "Buildings", x + 10, y + 2, 0xFFFFD27F);
        long active = all.stream().filter(b -> b.hasPurpose() && b.standing()).count();
        String summary = active + " giving buffs";
        g.drawString(font, summary, x + imageWidth - 10 - font.width(summary), y + 2, 0xFF55FF55);

        int top = y + 16;
        int bottom = y + imageHeight - 64;
        int rows = Math.max(1, (bottom - top) / BUILDING_ROW_HEIGHT);
        buildingScroll = Math.min(buildingScroll, Math.max(0, all.size() - rows));
        if (all.isEmpty()) {
            g.drawString(font, "No finished buildings on record.", x + 10, top + 4, 0xFFAAAAAA);
            g.drawString(font, "Built one before they were tracked?", x + 10, top + 16, 0xFFAAAAAA);
            g.drawString(font, "Press Check buildings to find it.", x + 10, top + 28, 0xFFAAAAAA);
            return;
        }
        for (int i = 0; i < rows && buildingScroll + i < all.size(); i++) {
            MonolithBlockEntity.BuildingEntry b = all.get(buildingScroll + i);
            int rowY = top + i * BUILDING_ROW_HEIGHT;
            g.fill(x + 8, rowY, x + imageWidth - 8, rowY + BUILDING_ROW_HEIGHT - 2, 0x40000000);
            String status;
            int statusColor;
            if (!b.standing()) {
                status = "✖ Damaged";
                statusColor = 0xFFFF5555;
            } else if (b.hasPurpose()) {
                status = "✔ Active";
                statusColor = 0xFF55FF55;
            } else {
                status = "No buff";
                statusColor = 0xFF888888;
            }
            g.drawString(font, font.plainSubstrByWidth(b.name(), imageWidth - 90), x + 12, rowY + 2, 0xFFFFFFFF);
            g.drawString(font, status, x + imageWidth - 12 - font.width(status), rowY + 2, statusColor);
            if (!b.purposeText().isEmpty()) {
                g.drawString(font, font.plainSubstrByWidth(b.purposeText(), imageWidth - 24), x + 12, rowY + 11,
                        b.standing() ? 0xFFAAAAAA : 0xFF666666);
            }
        }
        if (all.size() > rows) {
            String more = (buildingScroll + 1) + "-" + Math.min(all.size(), buildingScroll + rows) + " of " + all.size() + " (scroll)";
            g.drawString(font, more, x + 10, bottom + 4, 0xFF888888);
        }
    }

    // ---- Village Upgrades ----

    // ---- Upgrade tree ----

    /**
     * The village upgrade tree: three branches (Wealth, Military, Buildings), each node opened by the one
     * above it, bought with knowledge from the Library plus goods. Owned nodes are green, ones that can
     * be bought next are lit, and the Buildings branch is placeholders for later. Click a node to read
     * it; scroll to see the bottom of the longer branches.
     */
    private void renderTreeTab(GuiGraphics g, MonolithBlockEntity be, int x, int y, int mouseX, int mouseY) {
        g.drawString(font, "Upgrade Tree", x + 10, y + 2, 0xFFFFD27F);
        String know = "Knowledge: " + be.getKnowledge();
        g.drawString(font, know, x + imageWidth - 10 - font.width(know), y + 2, be.hasLibrary() ? 0xFF8EC9FF : 0xFF888888);

        int top = y + 12;
        int bottom = top + TREE_HEIGHT;
        g.fill(x + 4, top, x + imageWidth - 4, bottom, 0x40000000);
        for (VillageUpgradeTree.Branch branch : VillageUpgradeTree.Branch.values()) {
            int labelX = treeX(branchCentre(branch));
            g.drawCenteredString(font, branch.title, labelX, top + 3, 0xFFB9A6E0);
        }

        g.enableScissor(x + 4, top + 12, x + imageWidth - 4, bottom);
        for (VillageUpgradeTree.Node node : VillageUpgradeTree.nodes().values()) {
            for (String parentId : node.parents()) {
                VillageUpgradeTree.Node parent = VillageUpgradeTree.node(parentId);
                if (parent == null) continue;
                int colour = be.ownsNode(node.id()) ? 0xFF6FBF73 : be.ownsNode(parent.id()) ? 0xFF6E6280 : 0xFF332E3C;
                int px = treeX(parent.x()), py = treeY(parent.y()) + TREE_NODE / 2;
                int cx = treeX(node.x()), cy = treeY(node.y()) - TREE_NODE / 2;
                int midY = (py + cy) / 2;
                g.fill(px, py, px + 1, midY, colour);
                g.fill(Math.min(px, cx), midY, Math.max(px, cx) + 1, midY + 1, colour);
                g.fill(cx, midY, cx + 1, cy, colour);
            }
        }
        VillageUpgradeTree.Node hovered = null;
        for (VillageUpgradeTree.Node node : VillageUpgradeTree.nodes().values()) {
            int nx = treeX(node.x()) - TREE_NODE / 2;
            int ny = treeY(node.y()) - TREE_NODE / 2;
            boolean owned = be.ownsNode(node.id());
            boolean open = !owned && !node.placeholder() && parentsOwned(be, node);
            int fill = owned ? 0xFF20321F : node.placeholder() ? 0xFF1A171E : open ? 0xFF2E2838 : 0xFF241F2C;
            int edge = owned ? 0xFF6FBF73 : open ? 0xFFB9A6E0 : 0xFF3C3448;
            if (node.id().equals(selectedNode)) edge = 0xFFFFFFFF;
            g.fill(nx, ny, nx + TREE_NODE, ny + TREE_NODE, fill);
            g.renderOutline(nx, ny, TREE_NODE, TREE_NODE, edge);
            g.renderFakeItem(new net.minecraft.world.item.ItemStack(node.icon()), nx + 2, ny + 2);
            if (!owned && !open) g.fill(nx + 1, ny + 1, nx + TREE_NODE - 1, ny + TREE_NODE - 1, 0x99100D14);
            if (mouseX >= nx && mouseX < nx + TREE_NODE && mouseY >= ny && mouseY < ny + TREE_NODE
                    && mouseY >= top + 12 && mouseY < bottom) {
                hovered = node;
            }
        }
        g.disableScissor();
        if (hovered != null) {
            int lx = treeX(hovered.x()) - font.width(hovered.title()) / 2;
            int ly = treeY(hovered.y()) - TREE_NODE / 2 - 11;
            g.fill(lx - 2, ly - 1, lx + font.width(hovered.title()) + 2, ly + 9, 0xF0100D14);
            g.drawString(font, hovered.title(), lx, ly, 0xFFE8E2F0, false);
        }

        // What the selected node does and costs.
        int dy = bottom + 4;
        VillageUpgradeTree.Node node = selectedNode != null ? VillageUpgradeTree.node(selectedNode) : null;
        if (node == null) {
            g.drawString(font, "Click a node to see what it does.", x + 10, dy, 0xFF9A92A8);
            if (!be.hasLibrary()) g.drawString(font, "Build a Library to produce knowledge.", x + 10, dy + 11, 0xFF9A92A8);
            return;
        }
        boolean owned = be.ownsNode(node.id());
        g.drawString(font, node.title(), x + 10, dy, owned ? 0xFF6FBF73 : 0xFFE8E2F0);
        g.drawString(font, font.plainSubstrByWidth(node.description(), imageWidth - 20), x + 10, dy + 11, 0xFF9A92A8);
        String status;
        int statusColor;
        if (owned) {
            status = "\u2714 Unlocked";
            statusColor = 0xFF6FBF73;
        } else if (node.placeholder()) {
            status = node.costText();
            statusColor = 0xFF888888;
        } else if (!parentsOwned(be, node)) {
            status = "Unlock the node above it first";
            statusColor = 0xFFFF5555;
        } else {
            status = node.costText();
            statusColor = be.getKnowledge() >= node.knowledge() ? 0xFFFFD27F : 0xFFFF5555;
        }
        g.drawString(font, font.plainSubstrByWidth(status, imageWidth - 90), x + 10, dy + 24, statusColor);
    }

    private static boolean parentsOwned(MonolithBlockEntity be, VillageUpgradeTree.Node node) {
        for (String parent : node.parents()) if (!be.ownsNode(parent)) return false;
        return true;
    }

    private static int branchCentre(VillageUpgradeTree.Branch branch) {
        return switch (branch) {
            case WEALTH -> -3;
            case MILITARY -> 0;
            case BUILDINGS -> 3;
        };
    }

    /** Screen x of a tree column: the columns run -3 to 4, centred in the panel. */
    private int treeX(int column) {
        return leftPos + imageWidth / 2 + (int) Math.round((column - 0.5) * TREE_GRID_X);
    }

    private int treeY(int row) {
        return topPos + 30 + 12 + TREE_TOP + row * TREE_GRID_Y + treePanY;
    }

    @javax.annotation.Nullable
    private VillageUpgradeTree.Node treeNodeAt(double mouseX, double mouseY) {
        int top = topPos + 30 + 12 + 12;
        int bottom = topPos + 30 + 12 + TREE_HEIGHT;
        if (mouseY < top || mouseY >= bottom) return null;
        for (VillageUpgradeTree.Node node : VillageUpgradeTree.nodes().values()) {
            int nx = treeX(node.x()) - TREE_NODE / 2;
            int ny = treeY(node.y()) - TREE_NODE / 2;
            if (mouseX >= nx && mouseX < nx + TREE_NODE && mouseY >= ny && mouseY < ny + TREE_NODE) return node;
        }
        return null;
    }

    /**
     * Whether the local player is standing high enough with this village to buy an upgrade gated on
     * {@code required}. Read from the reputation HUD mirror, which tracks the player's nearest
     * village - and a player at this desk is inside the village the desk belongs to. The server
     * checks this again for real in MonolithUpgradePacket; this is only about explaining the button.
     */
    private static boolean meetsStanding(ReputationTier required) {
        return ClientReputationHud.hasVillage() && ClientReputationHud.tierOrdinal() >= required.ordinal();
    }

    private static String titleCase(String enumName) {
        return enumName.charAt(0) + enumName.substring(1).toLowerCase(Locale.ROOT);
    }
}

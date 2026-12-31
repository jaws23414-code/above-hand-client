package abovehand;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AboveHandClient implements ClientModInitializer {
    // Which features are switched on
    static boolean chunkFinder, fullbright, autoSprint;
    static boolean storageEsp, shulkerEsp, mobEsp, tracers, autoMine;
    private final List<BlockPos> storage = new ArrayList<>();
    private final List<BlockPos> shulkers = new ArrayList<>();
    static boolean hud = true;
    static boolean fly;
    // Settings you change by right-clicking in the menu
    static int flySpeed = 2, minChests = 4, scanRadius = 8, lineWidth = 2;
    private boolean wasFlying;
    static BlockPos waypoint, death;
    // Corner of each chunk that has storage, at the height of the lowest one
    private final List<BlockPos> found = new ArrayList<>();
    private int ticks;

    @Override
    public void onInitializeClient() {
        KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.above_hand_client.menu", InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) mc.gui.setScreen(new MenuScreen());
            if (mc.player == null || mc.level == null) {
                found.clear();
                storage.clear();
                shulkers.clear();
                waypoint = null;
                death = null;
                return;
            }
            if (mc.player.isDeadOrDying()) death = mc.player.blockPosition();
            if (autoSprint && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
                mc.player.setSprinting(true);
            }
            if (fly) {
                mc.player.getAbilities().mayfly = true;
                mc.player.getAbilities().setFlyingSpeed(0.05F * flySpeed);
                wasFlying = true;
            } else if (wasFlying) {
                // Put things back to normal when Fly is turned off
                if (!mc.player.isCreative() && !mc.player.isSpectator()) {
                    mc.player.getAbilities().mayfly = false;
                    mc.player.getAbilities().flying = false;
                }
                mc.player.getAbilities().setFlyingSpeed(0.05F);
                wasFlying = false;
            }
            // Fullbright uses night vision on your own screen
            if (fullbright) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            }
            // AutoMine holds the attack button down for you
            if (autoMine && mc.gui.screen() == null) mc.options.keyAttack.setDown(true);
            if (chunkFinder || storageEsp || shulkerEsp || tracers) {
                if (ticks++ % 20 == 0) scan(mc);
            }
            if (chunkFinder || storageEsp || shulkerEsp || mobEsp || tracers) draw(mc);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("above_hand_client", "hud"), this::drawHud);
    }

    // Look at loaded chunks around you for chests, hoppers and shulker boxes
    private void scan(Minecraft mc) {
        found.clear();
        storage.clear();
        shulkers.clear();
        int px = mc.player.blockPosition().getX() >> 4;
        int pz = mc.player.blockPosition().getZ() >> 4;
        for (int x = px - scanRadius; x <= px + scanRadius; x++) {
            for (int z = pz - scanRadius; z <= pz + scanRadius; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                int lowest = Integer.MAX_VALUE;
                int chests = 0;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity || be instanceof HopperBlockEntity
                            || be instanceof ShulkerBoxBlockEntity) {
                        lowest = Math.min(lowest, be.getBlockPos().getY());
                        if (be instanceof ChestBlockEntity) chests++;
                        if (be instanceof ShulkerBoxBlockEntity) shulkers.add(be.getBlockPos());
                        else storage.add(be.getBlockPos());
                    }
                }
                // Chunk Finder ignores chunks with too few chests
                if (chests >= minChests) found.add(new BlockPos(x * 16, lowest, z * 16));
            }
        }
    }

    // Draws the boxes and lines, visible through walls
    private void draw(Minecraft mc) {
        try (var ignored = mc.collectPerTickGizmos()) {
            if (chunkFinder) {
                for (BlockPos p : found) {
                    // A tall red column from the lowest storage block up to the sky
                    AABB column = new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 16, 320, p.getZ() + 16);
                    Gizmos.cuboid(column, GizmoStyle.strokeAndFill(0xFFFF0000, 3.0F, 0x20FF0000)).setAlwaysOnTop();
                }
            }
            if (storageEsp) {
                for (BlockPos p : storage) box(new AABB(p), 0xFFFFAA00);
            }
            if (shulkerEsp) {
                for (BlockPos p : shulkers) box(new AABB(p), 0xFFFF55FF);
            }
            if (mobEsp) {
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e instanceof Mob) box(e.getBoundingBox(), 0xFF55FF55);
                }
            }
            if (tracers) {
                // Lines start just in front of your eyes
                Vec3 start = mc.player.getEyePosition().add(mc.player.getViewVector(1.0F));
                for (BlockPos p : storage) line(start, p, 0xFFFFAA00);
                for (BlockPos p : shulkers) line(start, p, 0xFFFF55FF);
            }
        }
    }

    private void box(AABB area, int color) {
        Gizmos.cuboid(area, GizmoStyle.stroke(color, lineWidth)).setAlwaysOnTop();
    }

    private void line(Vec3 start, BlockPos end, int color) {
        Gizmos.line(start, Vec3.atCenterOf(end), color, lineWidth).setAlwaysOnTop();
    }

    private void drawHud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!hud || mc.player == null) return;
        BlockPos p = mc.player.blockPosition();
        List<String> lines = new ArrayList<>();
        lines.add("Above Hand Client");
        lines.add("XYZ " + p.getX() + " " + p.getY() + " " + p.getZ());
        lines.add("Facing " + mc.player.getDirection().getName() + "  FPS " + mc.getFps());
        if (chunkFinder) lines.add("Chunk Finder: " + found.size() + " found");
        if (fullbright) lines.add("Fullbright");
        if (autoSprint) lines.add("AutoSprint");
        if (storageEsp) lines.add("Storage ESP");
        if (shulkerEsp) lines.add("Shulker ESP");
        if (mobEsp) lines.add("Mob ESP");
        if (tracers) lines.add("Tracers");
        if (autoMine) lines.add("AutoMine");
        if (fly) lines.add("Fly x" + flySpeed);
        if (waypoint != null) lines.add("Waypoint " + waypoint.toShortString());
        if (death != null) lines.add("Last death " + death.toShortString());

        g.fill(4, 4, 170, 10 + lines.size() * 11, 0x90000000);
        g.fill(4, 4, 6, 10 + lines.size() * 11, 0xFFFF3333);
        int y = 8;
        for (String line : lines) {
            g.text(mc.font, line, 10, y, 0xFFFFFFFF, true);
            y += 11;
        }
    }
}

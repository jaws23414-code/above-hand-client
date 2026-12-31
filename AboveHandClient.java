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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

public class AboveHandClient implements ClientModInitializer {
    // Which features are switched on
    static boolean chunkFinder, fullbright, autoSprint;
    static boolean hud = true;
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
                waypoint = null;
                death = null;
                return;
            }
            if (mc.player.isDeadOrDying()) death = mc.player.blockPosition();
            if (autoSprint && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
                mc.player.setSprinting(true);
            }
            // Fullbright uses night vision on your own screen
            if (fullbright) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            }
            if (chunkFinder) {
                if (ticks++ % 20 == 0) scan(mc);
                draw(mc);
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("above_hand_client", "hud"), this::drawHud);
    }

    // Look at loaded chunks around you for chests, hoppers and shulker boxes
    private void scan(Minecraft mc) {
        found.clear();
        int px = mc.player.blockPosition().getX() >> 4;
        int pz = mc.player.blockPosition().getZ() >> 4;
        for (int x = px - 8; x <= px + 8; x++) {
            for (int z = pz - 8; z <= pz + 8; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                int lowest = Integer.MAX_VALUE;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity || be instanceof HopperBlockEntity
                            || be instanceof ShulkerBoxBlockEntity) {
                        lowest = Math.min(lowest, be.getBlockPos().getY());
                    }
                }
                if (lowest != Integer.MAX_VALUE) found.add(new BlockPos(x * 16, lowest, z * 16));
            }
        }
    }

    // Big red square, visible through the ground
    private void draw(Minecraft mc) {
        try (var ignored = mc.collectPerTickGizmos()) {
            for (BlockPos p : found) {
                AABB square = new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 16, p.getY() + 0.2, p.getZ() + 16);
                Gizmos.cuboid(square, GizmoStyle.strokeAndFill(0xFFFF0000, 3.0F, 0x40FF0000)).setAlwaysOnTop();
            }
        }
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

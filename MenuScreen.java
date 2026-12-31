package abovehand;

import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// The menu that opens with Right Shift
public class MenuScreen extends Screen {
    private int row;

    public MenuScreen() {
        super(Component.literal("Above Hand Client"));
    }

    @Override
    protected void init() {
        row = 0;
        add(() -> "Chunk Finder: " + onOff(AboveHandClient.chunkFinder),
                () -> AboveHandClient.chunkFinder = !AboveHandClient.chunkFinder);
        add(() -> "Fullbright: " + onOff(AboveHandClient.fullbright), () -> {
            AboveHandClient.fullbright = !AboveHandClient.fullbright;
            if (!AboveHandClient.fullbright && minecraft.player != null) {
                minecraft.player.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            }
        });
        add(() -> "AutoSprint: " + onOff(AboveHandClient.autoSprint),
                () -> AboveHandClient.autoSprint = !AboveHandClient.autoSprint);
        add(() -> "HUD: " + onOff(AboveHandClient.hud),
                () -> AboveHandClient.hud = !AboveHandClient.hud);
        add(() -> "Storage ESP: " + onOff(AboveHandClient.storageEsp),
                () -> AboveHandClient.storageEsp = !AboveHandClient.storageEsp);
        add(() -> "Shulker ESP: " + onOff(AboveHandClient.shulkerEsp),
                () -> AboveHandClient.shulkerEsp = !AboveHandClient.shulkerEsp);
        add(() -> "Mob ESP: " + onOff(AboveHandClient.mobEsp),
                () -> AboveHandClient.mobEsp = !AboveHandClient.mobEsp);
        add(() -> "Tracers: " + onOff(AboveHandClient.tracers),
                () -> AboveHandClient.tracers = !AboveHandClient.tracers);
        add(() -> "AutoMine: " + onOff(AboveHandClient.autoMine), () -> {
            AboveHandClient.autoMine = !AboveHandClient.autoMine;
            if (!AboveHandClient.autoMine) minecraft.options.keyAttack.setDown(false);
        });
        add(() -> "Set waypoint here", () -> {
            if (minecraft.player != null) AboveHandClient.waypoint = minecraft.player.blockPosition();
        });
    }

    private void add(Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
            action.run();
            button.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 80, height / 2 - 120 + row++ * 24, 160, 20).build());
    }

    private static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

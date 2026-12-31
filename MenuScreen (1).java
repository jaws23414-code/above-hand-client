package abovehand;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

// The menu that opens with Right Shift
public class MenuScreen extends Screen {
    private int row;
    private final List<Setting> settings = new ArrayList<>();

    private record Setting(Button button, Supplier<String> label, Runnable change) {}

    public MenuScreen() {
        super(Component.literal("Above Hand Client"));
    }

    @Override
    protected void init() {
        row = 0;
        settings.clear();
        add(() -> "Chunk Finder: " + onOff(AboveHandClient.chunkFinder) + " (" + AboveHandClient.minChests + " chests)",
                () -> AboveHandClient.chunkFinder = !AboveHandClient.chunkFinder,
                () -> AboveHandClient.minChests = AboveHandClient.minChests >= 10 ? 1 : AboveHandClient.minChests + 1);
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
        add(() -> "Storage ESP: " + onOff(AboveHandClient.storageEsp) + " (range " + AboveHandClient.scanRadius + ")",
                () -> AboveHandClient.storageEsp = !AboveHandClient.storageEsp,
                () -> AboveHandClient.scanRadius = AboveHandClient.scanRadius >= 16 ? 4 : AboveHandClient.scanRadius + 4);
        add(() -> "Shulker ESP: " + onOff(AboveHandClient.shulkerEsp),
                () -> AboveHandClient.shulkerEsp = !AboveHandClient.shulkerEsp);
        add(() -> "Mob ESP: " + onOff(AboveHandClient.mobEsp),
                () -> AboveHandClient.mobEsp = !AboveHandClient.mobEsp);
        add(() -> "Tracers: " + onOff(AboveHandClient.tracers) + " (width " + AboveHandClient.lineWidth + ")",
                () -> AboveHandClient.tracers = !AboveHandClient.tracers,
                () -> AboveHandClient.lineWidth = AboveHandClient.lineWidth % 5 + 1);
        add(() -> "AutoMine: " + onOff(AboveHandClient.autoMine), () -> {
            AboveHandClient.autoMine = !AboveHandClient.autoMine;
            if (!AboveHandClient.autoMine) minecraft.options.keyAttack.setDown(false);
        });
        add(() -> "Fly: " + onOff(AboveHandClient.fly) + " (speed " + AboveHandClient.flySpeed + ")",
                () -> AboveHandClient.fly = !AboveHandClient.fly,
                () -> AboveHandClient.flySpeed = AboveHandClient.flySpeed % 5 + 1);
        add(() -> "Set waypoint here", () -> {
            if (minecraft.player != null) AboveHandClient.waypoint = minecraft.player.blockPosition();
        });
    }

    private void add(Supplier<String> label, Runnable action, Runnable change) {
        Button button = add(label, action);
        settings.add(new Setting(button, label, change));
    }

    // Right-click a button to change its setting
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            for (Setting setting : settings) {
                if (setting.button().isMouseOver(event.x(), event.y())) {
                    setting.change().run();
                    setting.button().setMessage(Component.literal(setting.label().get()));
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private Button add(Supplier<String> label, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
            action.run();
            button.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 100, height / 2 - 120 + row++ * 22, 200, 20).build());
    }

    private static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

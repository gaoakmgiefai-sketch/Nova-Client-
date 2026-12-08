package dev.nova;

import dev.nova.gui.ClickGui;
import dev.nova.module.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import java.util.List;

public class Nova implements ClientModInitializer {
    // новые функции добавляй сюда
    public static final List<Feature> FEATURES = List.of(
        new KillAura(), new Esp(), new FullBright(), new TargetHud(), new Hud());

    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.nova.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyBinding.Category.create(Identifier.of("nova", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new ClickGui());
            if (mc.player == null || mc.world == null) return;
            for (Feature f : FEATURES) if (f.enabled) f.onTick();
        });
        HudElementRegistry.addLast(Identifier.of("nova", "hud"), (ctx, tick) -> {
            for (Feature f : FEATURES) if (f.enabled) f.onHud(ctx);
        });
    }
}

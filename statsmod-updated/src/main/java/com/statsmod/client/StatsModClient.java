package com.statsmod.client;

import com.statsmod.StatsCodec;
import com.statsmod.client.gui.SkillsScreen;
import com.statsmod.client.gui.StatsScreen;
import com.statsmod.network.NetPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class StatsModClient implements ClientModInitializer {

    // All keybinds live under their own "RPG Stats & Skills" category in Controls,
    // and are fully rebindable there since they're standard Fabric KeyBindings.
    public static KeyBinding OPEN_STATS_KEY;
    public static KeyBinding OPEN_SKILLS_KEY;

    // One keybind per equipped skill slot (1-5), unbound by default so they never collide with
    // the hotbar - the player picks their own key for each in Controls > RPG Stats & Skills.
    public static final KeyBinding[] USE_SKILL_KEYS = new KeyBinding[5];

    @Override
    public void onInitializeClient() {
        EnergyHud.register();

        OPEN_STATS_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.statsmod.open_stats",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.statsmod.rpg"
        ));

        OPEN_SKILLS_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.statsmod.open_skills",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                "category.statsmod.rpg"
        ));

        for (int i = 0; i < USE_SKILL_KEYS.length; i++) {
            USE_SKILL_KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.statsmod.use_skill_" + (i + 1),
                    InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_UNKNOWN, // unbound by default - assign in Controls
                    "category.statsmod.rpg"
            ));
        }

        ClientPlayNetworking.registerGlobalReceiver(NetPayloads.SyncStatsPayload.ID, (payload, context) -> {
            context.client().execute(() -> ClientStatsCache.set(StatsCodec.decode(payload.nbtJson())));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            if (client.currentScreen != null) return; // don't steal input while any screen is open

            while (OPEN_STATS_KEY.wasPressed()) {
                MinecraftClient.getInstance().setScreen(new StatsScreen());
            }
            while (OPEN_SKILLS_KEY.wasPressed()) {
                MinecraftClient.getInstance().setScreen(new SkillsScreen());
            }

            for (int i = 0; i < USE_SKILL_KEYS.length; i++) {
                final int slot = i;
                while (USE_SKILL_KEYS[slot].wasPressed()) {
                    ClientPlayNetworking.send(new NetPayloads.UseSkillPayload(slot));
                }
            }
        });
    }
}

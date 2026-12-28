package com.flashbackessentials;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Added to the mod only while testing on CI; never part of a released jar. */
public final class SmokeTest implements ClientModInitializer {
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getOverlay() != null || client.currentScreen == null) return;
            if (++ticks == 40) {
                // Loads every mixin target, so a hook that no longer matches is reported here.
                MixinEnvironment.getCurrentEnvironment().audit();
                System.out.println("SMOKE: passed");
                client.scheduleStop();
            }
        });
    }
}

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
                // Load every mixin target. Carry on past failures so one does not hide the rest.
                boolean ours = false;
                boolean complete = false;
                for (int attempt = 0; attempt < 40 && !complete; attempt++) {
                    try {
                        MixinEnvironment.getCurrentEnvironment().audit();
                        complete = true;
                    } catch (Throwable failure) {
                        StringBuilder why = new StringBuilder();
                        for (Throwable c = failure; c != null; c = c.getCause()) why.append(c.getMessage()).append(" | ");
                        System.out.println("SMOKE: failure " + why);
                        ours |= why.toString().contains("flashbackessentials");
                    }
                }
                System.out.println(!ours && complete ? "SMOKE: passed" : "SMOKE: failed ours=" + ours + " complete=" + complete);
                client.scheduleStop();
            }
        });
    }
}

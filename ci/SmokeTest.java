package com.flashbackessentials;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/** Added to the mod only while testing on CI; never part of a released jar. */
public final class SmokeTest implements ClientModInitializer {
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getOverlay() != null || client.currentScreen == null) return;
            if (++ticks == 40) {
                System.out.println(loadTargets() == 0 ? "SMOKE: passed" : "SMOKE: failed");
                client.scheduleStop();
            }
        });
    }

    /** Loads every class the add-on's mixins target, which applies them. Returns the number that failed. */
    private static int loadTargets() {
        ClassLoader loader = SmokeTest.class.getClassLoader();
        int failures = 0;
        int count = 0;
        try (InputStream config = loader.getResourceAsStream("flashbackessentials.mixins.json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(config)).getAsJsonObject();
            String root = json.get("package").getAsString().replace('.', '/');
            for (String key : new String[] {"mixins", "client"}) {
                if (!json.has(key)) continue;
                for (JsonElement entry : json.getAsJsonArray(key)) {
                    ClassNode node = new ClassNode();
                    String path = root + "/" + entry.getAsString().replace('.', '/') + ".class";
                    try (InputStream bytes = loader.getResourceAsStream(path)) {
                        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
                    }
                    for (AnnotationNode annotation : node.invisibleAnnotations) {
                        if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || annotation.values == null) continue;
                        for (int i = 0; i < annotation.values.size(); i += 2) {
                            Object name = annotation.values.get(i);
                            if (!name.equals("value") && !name.equals("targets")) continue;
                            for (Object target : (List<?>) annotation.values.get(i + 1)) {
                                String type = target instanceof Type t ? t.getClassName() : ((String) target).replace('/', '.');
                                try {
                                    Class.forName(type, false, loader);
                                    count++;
                                } catch (ClassNotFoundException missing) {
                                    if (type.startsWith("net.minecraft.")) failures++;
                                    System.out.println("SMOKE: not installed or missing: " + type);
                                } catch (Throwable failure) {
                                    failures++;
                                    StringBuilder why = new StringBuilder();
                                    for (Throwable c = failure; c != null; c = c.getCause()) why.append(c).append(" | ");
                                    System.out.println("SMOKE: " + entry.getAsString() + " -> " + type + ": " + why);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        System.out.println("SMOKE: loaded " + count + " targets, " + failures + " failed");
        return failures;
    }
}

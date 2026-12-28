"""Rewrite the 1.21.11 sources in place for an older release. Run on a throwaway checkout only.

Usage: python3 ci/port.py 1.21.10
"""
import json
import pathlib
import shutil
import sys

mc = sys.argv[1]
patch = int(mc.split(".")[2])
ROOT = pathlib.Path("src/main/java/com/flashbackessentials")


def swap(name, old, new, count=1):
    file = ROOT / name
    text = file.read_text(encoding="utf-8")
    if text.count(old) != count:
        raise SystemExit(f"{mc} {name}: expected {count} of {old!r}, found {text.count(old)}")
    file.write_text(text.replace(old, new), encoding="utf-8")


def drop_mixin(name):
    (ROOT / "mixin" / f"{name}.java").unlink()
    file = pathlib.Path("src/main/resources/flashbackessentials.mixins.json")
    data = json.loads(file.read_text())
    for key in ("client", "mixins"):
        if name in data.get(key, []):
            data[key].remove(name)
    file.write_text(json.dumps(data, indent=2))


if patch < 11:
    # Render layers are built from "phases" before 1.21.11; an access widener reaches them.
    shutil.copy("versions/1.21.10/UnsortedText.java", ROOT / "UnsortedText.java")
    drop_mixin("RenderSetupAccessor")
    drop_mixin("RenderLayerAccessor")
    shutil.copy("versions/1.21.10/port.accesswidener", "src/main/resources/port.accesswidener")
    with open("build.gradle", "a") as file:
        file.write("\nloom { accessWidenerPath = file('src/main/resources/port.accesswidener') }\n")
    meta = pathlib.Path("src/main/resources/fabric.mod.json")
    data = json.loads(meta.read_text())
    data["accessWidener"] = "port.accesswidener"
    meta.write_text(json.dumps(data, indent=2))

    swap("WorldTextRenderer.java", "RenderLayers.textBackgroundSeeThrough() : RenderLayers.textBackground()",
         "RenderLayer.getTextBackgroundSeeThrough() : RenderLayer.getTextBackground()")
    swap("mixin/DofGameRendererMixin.java", "net.minecraft.client.util.memory.ObjectAllocator",
         "net.minecraft.client.util.ObjectAllocator")
    swap("mixin/DofGameRendererMixin.java", "Lnet/minecraft/client/util/memory/ObjectAllocator;",
         "Lnet/minecraft/client/util/ObjectAllocator;")
    for view in ("pov/PageView.java", "pov/ScreenView.java"):
        swap(view, "this.screen.init(w, h)", "this.screen.init(client, w, h)")
        swap(view, "this.screen.resize(w, h)", "this.screen.resize(client, w, h)")

    # No sampler objects: the filter is set on the texture itself.
    dof = "dof/DofRenderer.java"
    swap(dof, "import net.minecraft.client.gl.GpuSampler;\n", "")
    swap(dof, "GpuSampler linear = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);", "FilterMode linear = FilterMode.LINEAR;")
    swap(dof, "GpuSampler nearest = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);", "FilterMode nearest = FilterMode.NEAREST;")
    for sampler in ("colorSampler", "depthSampler", "blurSampler"):
        swap(dof, f"GpuSampler {sampler}", f"FilterMode {sampler}")
    swap(dof, 'pass.bindTexture("DiffuseSampler", color, colorSampler);',
         'color.texture().setTextureFilter(colorSampler, false);\n         pass.bindSampler("DiffuseSampler", color);')
    swap(dof, 'pass.bindTexture("DepthSampler", depth, depthSampler);',
         'depth.texture().setTextureFilter(depthSampler, false);\n         pass.bindSampler("DepthSampler", depth);')
    swap(dof, 'pass.bindTexture("BlurSampler", blur, blurSampler);',
         'blur.texture().setTextureFilter(blurSampler, false);\n            pass.bindSampler("BlurSampler", blur);')


if patch < 10:
    # Fabric has no world render events here; hook the world renderer directly.
    shutil.copy("versions/1.21.9/WorldTextHookMixin.java", ROOT / "mixin/WorldTextHookMixin.java")
    file = pathlib.Path("src/main/resources/flashbackessentials.mixins.json")
    data = json.loads(file.read_text())
    data["client"].append("WorldTextHookMixin")
    file.write_text(json.dumps(data, indent=2))
    swap("FlashbackEssentials.java", "import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;\n", "")
    swap("FlashbackEssentials.java", "      WorldRenderEvents.AFTER_ENTITIES.register(WorldTextRenderer::render);\n", "")
    text = "WorldTextRenderer.java"
    swap(text, "import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;\n", "")
    swap(text, "render(WorldRenderContext context)", "render(VertexConsumerProvider consumers)")
    swap(text, "renderAll(context.gameRenderer().getCamera(), context.consumers(), new Matrix4f());",
         "renderAll(MinecraftClient.getInstance().gameRenderer.getCamera(), consumers, new Matrix4f());")


if patch < 11:
    # Camera.update took a BlockView before 1.21.11.
    camera = "mixin/MountCameraMixin.java"
    swap(camera, "World area", "net.minecraft.world.BlockView area")
    swap(camera, "Lnet/minecraft/world/World;", "Lnet/minecraft/world/BlockView;", (ROOT / camera).read_text().count("Lnet/minecraft/world/World;"))

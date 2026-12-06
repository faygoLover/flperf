package faygolover.flperf.mixin.client.overlay_crop;

import com.mojang.blaze3d.vertex.PoseStack;
import faygolover.flperf.client.OverlayCrop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пересчитывает координаты Superb Warfare RenderHelper для обрезанных без потерь прицелов и HUD-оверлеев. */
@Pseudo
@Mixin(targets = "com.atsuishio.superbwarfare.client.RenderHelper", remap = false)
public abstract class SuperbWarfareRenderHelperMixin {
    @Unique private static boolean flperf$remapping;
    @Unique private static final float[] flperf$buf = new float[8];

    @Shadow(remap = false)
    public static void preciseBlit(GuiGraphics gg, ResourceLocation loc, float x, float y, float blitOffset,
                                   float uOffset, float vOffset, float w, float h, float texW, float texH) {}

    @Shadow(remap = false)
    private static void innerBlit(PoseStack pose, ResourceLocation loc, float x1, float x2, float y1, float y2,
                                  float blitOffset, float minU, float maxU, float minV, float maxV, int color) {}

    @Shadow(remap = false)
    private static void innerBlit(PoseStack pose, ResourceLocation loc, float x1, float x2, float y1, float y2,
                                  float blitOffset, float minU, float maxU, float minV, float maxV,
                                  float alpha, boolean blend) {}

    @Inject(method = "preciseBlit(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/ResourceLocation;FFFFFFFFF)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void flperf$cropPrecise(GuiGraphics gg, ResourceLocation loc, float x, float y, float blitOffset,
                                           float uOffset, float vOffset, float w, float h, float texW, float texH,
                                           CallbackInfo ci) {
        if (flperf$remapping || texW == 0f || texH == 0f) return;
        OverlayCrop.Crop crop = OverlayCrop.get(loc);
        if (crop == null) return;
        int r = OverlayCrop.remap(crop, x, x + w, y, y + h,
                uOffset / texW, (uOffset + w) / texW, vOffset / texH, (vOffset + h) / texH, flperf$buf);
        if (r == 0) return;
        ci.cancel();
        if (r < 0) return;
        float nw = flperf$buf[1] - flperf$buf[0];
        float nh = flperf$buf[3] - flperf$buf[2];
        float ndu = flperf$buf[5] - flperf$buf[4];
        float ndv = flperf$buf[7] - flperf$buf[6];
        if (ndu <= 1e-6f || ndv <= 1e-6f) return;
        float nTexW = nw / ndu;
        float nTexH = nh / ndv;
        flperf$remapping = true;
        try {
            preciseBlit(gg, loc, flperf$buf[0], flperf$buf[2], blitOffset,
                    flperf$buf[4] * nTexW, flperf$buf[6] * nTexH, nw, nh, nTexW, nTexH);
        } finally {
            flperf$remapping = false;
        }
    }

    @Inject(method = "innerBlit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/ResourceLocation;FFFFFFFFFI)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void flperf$cropInnerColor(PoseStack pose, ResourceLocation loc, float x1, float x2, float y1, float y2,
                                              float blitOffset, float minU, float maxU, float minV, float maxV,
                                              int color, CallbackInfo ci) {
        if (flperf$remapping) return;
        OverlayCrop.Crop crop = OverlayCrop.get(loc);
        if (crop == null) return;
        int r = OverlayCrop.remap(crop, x1, x2, y1, y2, minU, maxU, minV, maxV, flperf$buf);
        if (r == 0) return;
        ci.cancel();
        if (r < 0) return;
        flperf$remapping = true;
        try {
            innerBlit(pose, loc, flperf$buf[0], flperf$buf[1], flperf$buf[2], flperf$buf[3], blitOffset,
                    flperf$buf[4], flperf$buf[5], flperf$buf[6], flperf$buf[7], color);
        } finally {
            flperf$remapping = false;
        }
    }

    @Inject(method = "innerBlit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/ResourceLocation;FFFFFFFFFFZ)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void flperf$cropInnerAlpha(PoseStack pose, ResourceLocation loc, float x1, float x2, float y1, float y2,
                                              float blitOffset, float minU, float maxU, float minV, float maxV,
                                              float alpha, boolean blend, CallbackInfo ci) {
        if (flperf$remapping) return;
        OverlayCrop.Crop crop = OverlayCrop.get(loc);
        if (crop == null) return;
        int r = OverlayCrop.remap(crop, x1, x2, y1, y2, minU, maxU, minV, maxV, flperf$buf);
        if (r == 0) return;
        ci.cancel();
        if (r < 0) return;
        flperf$remapping = true;
        try {
            innerBlit(pose, loc, flperf$buf[0], flperf$buf[1], flperf$buf[2], flperf$buf[3], blitOffset,
                    flperf$buf[4], flperf$buf[5], flperf$buf[6], flperf$buf[7], alpha, blend);
        } finally {
            flperf$remapping = false;
        }
    }
}

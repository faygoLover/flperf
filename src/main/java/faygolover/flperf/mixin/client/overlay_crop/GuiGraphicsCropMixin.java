package faygolover.flperf.mixin.client.overlay_crop;

import faygolover.flperf.client.OverlayCrop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пересчитывает координаты GuiGraphics.innerBlit для обрезанных без потерь 2D-оверлеев (butchery и др.). */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsCropMixin {
    @Unique private static boolean flperf$remapping;
    @Unique private static final float[] flperf$buf = new float[8];

    @Shadow
    abstract void innerBlit(ResourceLocation loc, int x1, int x2, int y1, int y2, int blitOffset,
                            float minU, float maxU, float minV, float maxV);

    @Shadow
    abstract void innerBlit(ResourceLocation loc, int x1, int x2, int y1, int y2, int blitOffset,
                            float minU, float maxU, float minV, float maxV,
                            float red, float green, float blue, float alpha);

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", at = @At("HEAD"), cancellable = true)
    private void flperf$crop10(ResourceLocation loc, int x1, int x2, int y1, int y2, int blitOffset,
                               float minU, float maxU, float minV, float maxV, CallbackInfo ci) {
        if (flperf$remapping) return;
        OverlayCrop.Crop crop = OverlayCrop.get(loc);
        if (crop == null) return;
        int r = OverlayCrop.remap(crop, x1, x2, y1, y2, minU, maxU, minV, maxV, flperf$buf);
        if (r == 0) return;
        ci.cancel();
        if (r < 0) return;
        flperf$remapping = true;
        try {
            innerBlit(loc, Math.round(flperf$buf[0]), Math.round(flperf$buf[1]),
                    Math.round(flperf$buf[2]), Math.round(flperf$buf[3]), blitOffset,
                    flperf$buf[4], flperf$buf[5], flperf$buf[6], flperf$buf[7]);
        } finally {
            flperf$remapping = false;
        }
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void flperf$crop14(ResourceLocation loc, int x1, int x2, int y1, int y2, int blitOffset,
                               float minU, float maxU, float minV, float maxV,
                               float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (flperf$remapping) return;
        OverlayCrop.Crop crop = OverlayCrop.get(loc);
        if (crop == null) return;
        int r = OverlayCrop.remap(crop, x1, x2, y1, y2, minU, maxU, minV, maxV, flperf$buf);
        if (r == 0) return;
        ci.cancel();
        if (r < 0) return;
        flperf$remapping = true;
        try {
            innerBlit(loc, Math.round(flperf$buf[0]), Math.round(flperf$buf[1]),
                    Math.round(flperf$buf[2]), Math.round(flperf$buf[3]), blitOffset,
                    flperf$buf[4], flperf$buf[5], flperf$buf[6], flperf$buf[7],
                    red, green, blue, alpha);
        } finally {
            flperf$remapping = false;
        }
    }
}

package faygolover.flperf.mixin.client.texture_gc;

import faygolover.flperf.client.TextureGc;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** Отслеживает использование тяжёлых SimpleTexture и периодически выгружает неиспользуемые из VRAM. */
@Mixin(TextureManager.class)
public abstract class TextureManagerGcMixin {
    @Shadow @Final private Map<ResourceLocation, AbstractTexture> byPath;

    @Inject(method = "_bind", at = @At("HEAD"))
    private void flperf$touchBind(ResourceLocation path, CallbackInfo ci) {
        TextureGc.touch(path);
    }

    @Inject(method = "getTexture(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/texture/AbstractTexture;", at = @At("HEAD"))
    private void flperf$touchGet(ResourceLocation path, CallbackInfoReturnable<AbstractTexture> cir) {
        TextureGc.touch(path);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void flperf$gcTick(CallbackInfo ci) {
        TextureGc.tick(this.byPath);
    }
}

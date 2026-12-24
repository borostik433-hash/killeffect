package com.killeffect.mixin;

import com.killeffect.Fx;
import com.killeffect.FxHolder;
import com.killeffect.KillEffectClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void killeffect$update(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
        Fx fx = KillEffectClient.get(entity.getId());
        // render states are reused, so always overwrite
        ((FxHolder) state).killeffect$set(fx, fx == null ? 0 : Math.min(Fx.FINALE, fx.age + tickDelta));
        if (fx != null) {
            state.deathTime = 0; // no vanilla fall-over
            state.hurt = false;  // no red flash
        }
    }

    // players override scale(), so the transform goes here
    @Inject(method = "setupTransforms", at = @At("TAIL"))
    private void killeffect$transform(LivingEntityRenderState state, MatrixStack matrices, float bodyYaw, float baseHeight, CallbackInfo ci) {
        FxHolder holder = (FxHolder) state;
        Fx fx = holder.killeffect$getFx();
        if (fx == null) return;
        if (fx.done) {
            matrices.scale(0.001f, 0.001f, 0.001f); // body shattered / burst
            return;
        }
        float time = holder.killeffect$getTime();
        float p = time / Fx.FINALE;
        if (fx.type == Fx.Type.BUBBLE) {
            float wobble = MathHelper.sin(time * 2.2f) * 0.07f * p;
            float wide = 1f + 1.4f * p * p + wobble;
            matrices.translate(0f, 0.6f * p, 0f);
            matrices.scale(wide, 1f + 0.45f * p * p - wobble, wide);
        } else if (fx.type == Fx.Type.BURN) {
            matrices.scale(1f - 0.1f * p, 1f - 0.35f * p * p, 1f - 0.1f * p);
        }
    }

    @Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true)
    private void killeffect$color(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        FxHolder holder = (FxHolder) state;
        Fx fx = holder.killeffect$getFx();
        if (fx == null) return;
        float p = Math.min(1f, holder.killeffect$getTime() / 10f);
        int r = 255, g = 255, b = 255;
        switch (fx.type) {
            case FREEZE -> { r = (int) (255 - 145 * p); g = (int) (255 - 50 * p); }
            case BURN -> { r = (int) (255 - 200 * p); g = (int) (255 - 225 * p); b = (int) (255 - 235 * p); }
            case BUBBLE -> { r = (int) (255 - 60 * p); g = (int) (255 - 20 * p); }
        }
        cir.setReturnValue(0xFF000000 | r << 16 | g << 8 | b);
    }
}

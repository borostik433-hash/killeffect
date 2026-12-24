package com.killeffect.mixin;

import com.killeffect.Fx;
import com.killeffect.FxHolder;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements FxHolder {
    @Unique private Fx killeffect$fx;
    @Unique private float killeffect$time;

    @Override public Fx killeffect$getFx() { return killeffect$fx; }
    @Override public float killeffect$getTime() { return killeffect$time; }
    @Override public void killeffect$set(Fx fx, float time) {
        killeffect$fx = fx;
        killeffect$time = time;
    }
}

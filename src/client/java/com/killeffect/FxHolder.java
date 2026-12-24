package com.killeffect;

/** Added to LivingEntityRenderState by a mixin. */
public interface FxHolder {
    Fx killeffect$getFx();
    float killeffect$getTime();
    void killeffect$set(Fx fx, float time);
}

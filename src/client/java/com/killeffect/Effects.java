package com.killeffect;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Vanilla particles only, with a small fixed budget per kill. */
final class Effects {
    private static boolean tooFar(Fx fx) {
        var player = MinecraftClient.getInstance().player;
        return player == null || player.squaredDistanceTo(fx.x, fx.y, fx.z) > 48 * 48;
    }

    static void start(ClientWorld w, Fx fx) {
        switch (fx.type) {
            case FREEZE -> sound(w, fx, SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 1f, 0.7f);
            case BURN -> sound(w, fx, SoundEvents.ITEM_FIRECHARGE_USE, 1f, 0.8f);
            case BUBBLE -> sound(w, fx, SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, 1.2f, 0.6f);
        }
    }

    static void tick(ClientWorld w, Fx fx) {
        if (tooFar(fx)) return;
        switch (fx.type) {
            case FREEZE -> {
                cloud(w, fx, ParticleTypes.SNOWFLAKE, 4, 0.8, 0.0, -0.02);
                if (fx.age % 6 == 0) sound(w, fx, SoundEvents.BLOCK_GLASS_PLACE, 0.6f, 1.5f);
            }
            case BURN -> {
                cloud(w, fx, ParticleTypes.FLAME, 5, 0.6, 0.0, 0.03);
                cloud(w, fx, ParticleTypes.SMOKE, 2, 0.6, 0.0, 0.05);
                if (fx.age % 3 == 0) cloud(w, fx, ParticleTypes.LAVA, 1, 0.4, 0.0, 0.0);
                if (fx.age % 5 == 0) sound(w, fx, SoundEvents.BLOCK_FIRE_AMBIENT, 1.5f, 1f);
            }
            case BUBBLE -> {
                // thin shell of popping bubbles around the swelling body
                double r = fx.width * (0.7 + fx.age / (double) Fx.FINALE);
                for (int i = 0; i < 4; i++) {
                    double a = random(0, Math.PI * 2);
                    add(w, ParticleTypes.BUBBLE_POP, fx.x + Math.cos(a) * r,
                            fx.y + random(0.1, fx.height), fx.z + Math.sin(a) * r, 0, 0.02, 0);
                }
                if (fx.age % 4 == 0) sound(w, fx, SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 1f, 0.5f + fx.age * 0.05f);
            }
        }
    }

    static void finale(ClientWorld w, Fx fx) {
        if (tooFar(fx)) return;
        switch (fx.type) {
            case FREEZE -> {
                burst(w, fx, new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.ICE.getDefaultState()), 45, 0.15);
                burst(w, fx, ParticleTypes.SNOWFLAKE, 20, 0.12);
                sound(w, fx, SoundEvents.BLOCK_GLASS_BREAK, 1.5f, 0.8f);
            }
            case BURN -> {
                cloud(w, fx, ParticleTypes.ASH, 30, 1.0, 0.0, 0.0);
                cloud(w, fx, ParticleTypes.LARGE_SMOKE, 15, 0.8, 0.0, 0.04);
                cloud(w, fx, ParticleTypes.CAMPFIRE_COSY_SMOKE, 3, 0.4, 0.0, 0.05);
                sound(w, fx, SoundEvents.BLOCK_FIRE_EXTINGUISH, 1f, 0.7f);
            }
            case BUBBLE -> {
                burst(w, fx, ParticleTypes.SPLASH, 40, 0.3);
                burst(w, fx, ParticleTypes.BUBBLE_POP, 30, 0.2);
                burst(w, fx, ParticleTypes.CLOUD, 12, 0.18);
                sound(w, fx, SoundEvents.ENTITY_GENERIC_SPLASH, 1.3f, 1.4f);
                sound(w, fx, SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, 1.5f, 1.6f);
            }
        }
    }

    private static void cloud(ClientWorld w, Fx fx, ParticleEffect p, int count, double spread, double vx, double vy) {
        double s = fx.width * spread;
        for (int i = 0; i < count; i++) {
            add(w, p, fx.x + random(-s, s), fx.y + random(0, fx.height), fx.z + random(-s, s), vx, vy, 0);
        }
    }

    private static void burst(ClientWorld w, Fx fx, ParticleEffect p, int count, double speed) {
        for (int i = 0; i < count; i++) {
            add(w, p, fx.x + random(-0.3, 0.3), fx.y + random(0.2, fx.height), fx.z + random(-0.3, 0.3),
                    random(-speed, speed), random(0, speed), random(-speed, speed));
        }
    }

    private static void add(ClientWorld w, ParticleEffect p, double x, double y, double z, double vx, double vy, double vz) {
        w.addParticleClient(p, x, y, z, vx, vy, vz);
    }

    private static void sound(ClientWorld w, Fx fx, SoundEvent s, float volume, float pitch) {
        w.playSoundClient(fx.x, fx.y, fx.z, s, SoundCategory.PLAYERS, volume, pitch, false);
    }

    private static double random(double min, double max) {
        return min >= max ? min : ThreadLocalRandom.current().nextDouble(min, max);
    }
}

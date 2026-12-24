package com.killeffect;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;

public class KillEffectClient implements ClientModInitializer {
    private static final Map<Integer, Fx> ACTIVE = new HashMap<>();
    private static final Map<Integer, Long> HIT = new HashMap<>();
    private static final Set<Integer> IGNORED = new HashSet<>();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("killeffect.properties");

    private static String mode = "random";
    private static boolean onlyMine = true;
    private static ClientWorld lastWorld;
    private static long ticks;

    public static Fx get(int entityId) {
        return ACTIVE.get(entityId);
    }

    @Override
    public void onInitializeClient() {
        load();
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) HIT.put(entity.getId(), ticks);
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(KillEffectClient::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = ClientCommandManager.literal("killeffect");
            for (String m : new String[]{"freeze", "burn", "bubble", "random", "off"}) {
                root.then(ClientCommandManager.literal(m).executes(c -> {
                    mode = m;
                    save();
                    c.getSource().sendFeedback(Text.literal("Kill Effect: " + m));
                    return 1;
                }));
            }
            for (String who : new String[]{"mine", "all"}) {
                root.then(ClientCommandManager.literal(who).executes(c -> {
                    onlyMine = who.equals("mine");
                    save();
                    c.getSource().sendFeedback(Text.literal("Kill Effect: " + who));
                    return 1;
                }));
            }
            dispatcher.register(root);
        });
    }

    private static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world != lastWorld) {
            ACTIVE.clear();
            HIT.clear();
            IGNORED.clear();
            lastWorld = world;
        }
        if (world == null || client.isPaused()) return;
        ticks++;
        HIT.values().removeIf(t -> ticks - t > 100);

        Set<Integer> dead = new HashSet<>();
        for (Entity e : world.getEntities()) {
            if (!(e instanceof LivingEntity living) || !living.isDead() || e == client.player) continue;
            int id = e.getId();
            dead.add(id);
            if (IGNORED.contains(id)) continue;
            Fx fx = ACTIVE.get(id);
            if (fx == null) {
                if (mode.equals("off") || (onlyMine && !HIT.containsKey(id))) {
                    IGNORED.add(id);
                    continue;
                }
                fx = new Fx(pick());
                copy(living, fx);
                ACTIVE.put(id, fx);
                Effects.start(world, fx);
            }
            copy(living, fx);
            fx.age++;
            if (!fx.done) {
                if (fx.age >= Fx.FINALE) finish(world, fx);
                else Effects.tick(world, fx);
            }
        }
        // body disappeared (or entity respawned)
        ACTIVE.entrySet().removeIf(entry -> {
            if (dead.contains(entry.getKey())) return false;
            if (!entry.getValue().done) finish(world, entry.getValue());
            return true;
        });
        IGNORED.retainAll(dead);
    }

    private static void finish(ClientWorld world, Fx fx) {
        fx.done = true;
        Effects.finale(world, fx);
    }

    private static void copy(LivingEntity e, Fx fx) {
        fx.x = e.getX();
        fx.y = e.getY();
        fx.z = e.getZ();
        fx.width = e.getWidth();
        fx.height = e.getHeight();
    }

    private static Fx.Type pick() {
        return switch (mode) {
            case "freeze" -> Fx.Type.FREEZE;
            case "burn" -> Fx.Type.BURN;
            case "bubble" -> Fx.Type.BUBBLE;
            default -> Fx.Type.values()[(int) (Math.random() * 3)];
        };
    }

    private static void load() {
        if (!Files.exists(CONFIG)) return;
        try (var in = Files.newBufferedReader(CONFIG)) {
            Properties p = new Properties();
            p.load(in);
            mode = p.getProperty("mode", "random");
            onlyMine = Boolean.parseBoolean(p.getProperty("onlyMine", "true"));
        } catch (IOException ignored) {
            // keep defaults
        }
    }

    private static void save() {
        try {
            Files.writeString(CONFIG, "mode=" + mode + "\nonlyMine=" + onlyMine + "\n");
        } catch (IOException ignored) {
            // setting stays for this session
        }
    }
}

package com.elemental;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FireStaff extends Item {
    private static final String[] NAMES = {"Flame Burst", "Fire Dash", "Flame Ring", "Fire Shield", "Meteor Blast"};
    private static final int[] COSTS = {15, 20, 30, 25, 50};
    private static final Map<UUID, Integer> SELECTED = new HashMap<>();

    public FireStaff(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        UUID id = player.getUUID();
        int i = SELECTED.getOrDefault(id, 0);
        if (player.isShiftKeyDown()) {
            i = (i + 1) % NAMES.length;
            SELECTED.put(id, i);
            show(player, NAMES[i] + " (" + COSTS[i] + " mana)");
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!Mana.spend(id, COSTS[i])) {
            show(player, "Not enough mana: " + Mana.get(id));
            return InteractionResult.FAIL;
        }
        Vec3 look = player.getLookAngle();
        switch (i) {
            case 0 -> { // cone of fire in front
                for (int d = 1; d <= 8; d++) flames(world, player.getEyePosition().add(look.scale(d)), 8);
                for (LivingEntity t : near(world, player, 8)) {
                    if (t.position().subtract(player.position()).normalize().dot(look) > 0.8) burn(world, player, t, 6);
                }
            }
            case 1 -> {
                player.push(look.x * 1.8, 0.4, look.z * 1.8);
                player.hurtMarked = true;
                flames(world, player.position(), 30);
            }
            case 2 -> {
                for (int a = 0; a < 36; a++) {
                    double r = Math.toRadians(a * 10);
                    flames(world, player.position().add(Math.cos(r) * 4, 0.3, Math.sin(r) * 4), 3);
                }
                for (LivingEntity t : near(world, player, 4)) burn(world, player, t, 5);
            }
            case 3 -> {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));
                flames(world, player.position().add(0, 1, 0), 40);
            }
            default -> {
                Vec3 target = player.pick(24, 1.0F, false).getLocation();
                world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y, target.z, 1, 0, 0, 0, 0);
                flames(world, target, 80);
                for (LivingEntity t : world.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(28), e -> e != player && e.position().distanceTo(target) < 5)) {
                    burn(world, player, t, 12);
                }
            }
        }
        world.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.getCooldowns().addCooldown(stack, 20);
        show(player, NAMES[i] + " | Mana: " + Mana.get(id));
        return InteractionResult.SUCCESS;
    }

    private static void show(Player player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    private static java.util.List<LivingEntity> near(ServerLevel world, Player player, double radius) {
        return world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && e.distanceTo(player) <= radius);
    }

    private static void burn(ServerLevel world, Player player, LivingEntity target, float damage) {
        target.hurtServer(world, world.damageSources().playerAttack(player), damage);
        target.igniteForSeconds(5);
    }

    private static void flames(ServerLevel world, Vec3 p, int count) {
        world.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, count, 0.3, 0.3, 0.3, 0.03);
    }
}

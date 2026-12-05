package com.originalheroes;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Abilities {
    // Animation ids, used by the client model.
    public static final int ANIM_STRIKE = 1, ANIM_THROW = 2, ANIM_BURST = 3, ANIM_PULL = 4, ANIM_TRANSFORM = 5,
            ANIM_SPIN = 6, ANIM_IMPALE = 7, ANIM_LEAP = 8;

    public static void transform(ServerPlayer p, Hero hero) {
        HeroData.setHero(p, hero);
        playTransform(p);
        p.displayClientMessage(Component.translatable("msg.originalheroes.became",
                Component.translatable("hero.originalheroes." + hero.id)), false);
        Network.sync(p);
        showQuest(p);
    }

    public static void playTransform(ServerPlayer p) {
        particles(p, ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 80, 0.5);
        sound(p, SoundEvents.BEACON_ACTIVATE);
        Network.anim(p, ANIM_TRANSFORM);
    }

    public static void showQuest(ServerPlayer p) {
        Hero h = HeroData.hero(p);
        if (h == Hero.NONE) return;
        int l = HeroData.level(p, h);
        if (l >= 3) {
            p.displayClientMessage(Component.translatable("msg.originalheroes.max"), false);
        } else {
            int goal = HeroData.goal(l);
            p.displayClientMessage(Component.translatable("msg.originalheroes.quest", l,
                    HeroData.kills(p, h), goal, HeroData.uses(p, h), goal, l + 1), false);
        }
    }

    /** Slots 1-3 unlock at the same level. Vajra also has slot 4 (level 2) and 5 (level 3). */
    public static void use(ServerPlayer p, int slot) {
        Hero h = HeroData.hero(p);
        if (h == Hero.NONE || slot < 1 || slot > (h == Hero.VAJRA ? 5 : 3) || p.isSpectator()) return;
        if (HeroData.level(p, h) < (slot > 3 ? slot - 2 : slot)) {
            p.displayClientMessage(Component.translatable("msg.originalheroes.locked", slot), true);
            return;
        }
        long now = p.level().getGameTime();
        String key = "cooldown" + slot;
        long ready = HeroData.tag(p).getLong(key);
        if (now < ready && ready - now < 1200) {
            p.displayClientMessage(Component.translatable("msg.originalheroes.cooldown", (ready - now) / 20 + 1), true);
            return;
        }
        HeroData.tag(p).putLong(key, now + slot * 80L);

        switch (h) {
            case SURYA -> surya(p, slot);
            case PRAHARI -> prahari(p, slot);
            case BEL -> bel(p, slot);
            case VAJRA -> vajra(p, slot);
            default -> {}
        }
        HeroData.addUse(p, h);
        Network.sync(p);
    }

    private static void surya(ServerPlayer p, int slot) {
        if (slot == 1) {            // sun dash
            tunnel(p);
            launch(p, p.getLookAngle().scale(2.0));
            near(p, 3.5).forEach(e -> hit(p, e, 8, 1.0));
            particles(p, ParticleTypes.FLAME, p.position().add(0, 1, 0), 40, 0.4);
            finish(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, ANIM_STRIKE);
        } else if (slot == 2) {     // ground slam
            near(p, 6).forEach(e -> hit(p, e, 10, 1.6));
            particles(p, ParticleTypes.EXPLOSION, p.position(), 12, 2.5);
            crater(p);
            finish(p, SoundEvents.GENERIC_EXPLODE, ANIM_BURST);
        } else {                    // sun beam
            LivingEntity target = beam(p, ParticleTypes.FLAME, 32);
            if (target != null) { hit(p, target, 16, 0.5); target.setSecondsOnFire(6); }
            finish(p, SoundEvents.BLAZE_SHOOT, ANIM_THROW);
        }
    }

    private static void prahari(ServerPlayer p, int slot) {
        if (slot == 1) {            // thrown disc
            LivingEntity target = beam(p, ParticleTypes.CRIT, 24);
            if (target != null) { hit(p, target, 8, 0.6); effect(target, MobEffects.WEAKNESS, 100, 0); }
            finish(p, SoundEvents.TRIDENT_THROW, ANIM_THROW);
        } else if (slot == 2) {     // smoke screen
            near(p, 6).forEach(e -> { effect(e, MobEffects.BLINDNESS, 120, 0); effect(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 2); });
            effect(p, MobEffects.INVISIBILITY, 120, 0);
            particles(p, ParticleTypes.CAMPFIRE_COSY_SMOKE, p.position().add(0, 1, 0), 120, 2.0);
            finish(p, SoundEvents.FIRE_EXTINGUISH, ANIM_BURST);
        } else {                    // lantern sight
            near(p, 24).forEach(e -> effect(e, MobEffects.GLOWING, 300, 0));
            effect(p, MobEffects.NIGHT_VISION, 600, 0);
            particles(p, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 60, 1.5);
            finish(p, SoundEvents.BEACON_POWER_SELECT, ANIM_BURST);
        }
    }

    private static void bel(ServerPlayer p, int slot) {
        if (slot == 1) {            // vine grapple
            HitResult result = p.pick(32, 0, false);
            if (result instanceof BlockHitResult && result.getType() == HitResult.Type.BLOCK) {
                line(p, ParticleTypes.HAPPY_VILLAGER, p.getEyePosition(), result.getLocation());
                launch(p, result.getLocation().subtract(p.position()).normalize().scale(1.8).add(0, 0.35, 0));
            }
            finish(p, SoundEvents.FISHING_BOBBER_THROW, ANIM_PULL);
        } else if (slot == 2) {     // vine snare
            LivingEntity target = beam(p, ParticleTypes.COMPOSTER, 24);
            if (target != null) { hit(p, target, 4, 0); effect(target, MobEffects.MOVEMENT_SLOWDOWN, 160, 6); }
            finish(p, SoundEvents.GRASS_PLACE, ANIM_THROW);
        } else {                    // vine whirl
            near(p, 7).forEach(e -> { hit(p, e, 12, 1.8); effect(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 2); });
            particles(p, ParticleTypes.SWEEP_ATTACK, p.position().add(0, 1, 0), 30, 3.0);
            finish(p, SoundEvents.PLAYER_ATTACK_SWEEP, ANIM_BURST);
        }
    }

    private static void vajra(ServerPlayer p, int slot) {
        if (slot == 1) {            // claw lunge
            launch(p, p.getLookAngle().scale(1.3).add(0, 0.2, 0));
            near(p, 4).forEach(e -> hit(p, e, 9, 0.5));
            particles(p, ParticleTypes.SWEEP_ATTACK, p.position().add(0, 1, 0), 6, 0.8);
            finish(p, SoundEvents.PLAYER_ATTACK_STRONG, ANIM_STRIKE);
        } else if (slot == 2) {     // claw spin
            near(p, 4.5).forEach(e -> hit(p, e, 12, 1.0));
            particles(p, ParticleTypes.SWEEP_ATTACK, p.position().add(0, 1, 0), 24, 2.0);
            finish(p, SoundEvents.PLAYER_ATTACK_SWEEP, ANIM_SPIN);
        } else if (slot == 3) {     // fury
            effect(p, MobEffects.DAMAGE_BOOST, 300, 1);
            effect(p, MobEffects.MOVEMENT_SPEED, 300, 1);
            effect(p, MobEffects.REGENERATION, 300, 2);
            particles(p, ParticleTypes.ANGRY_VILLAGER, p.position().add(0, 1.5, 0), 20, 0.7);
            finish(p, SoundEvents.RAVAGER_ROAR, ANIM_BURST);
        } else if (slot == 4) {     // impale: drive both claws into one target and pin it
            LivingEntity target = beam(p, ParticleTypes.CRIT, 6);
            if (target != null) {
                hit(p, target, 14, 0);
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, 60, 6);
                particles(p, ParticleTypes.DAMAGE_INDICATOR, target.position().add(0, target.getBbHeight() / 2, 0), 20, 0.3);
            }
            finish(p, SoundEvents.TRIDENT_HIT, ANIM_IMPALE);
        } else {                    // leap: jump, then strike the ground on landing
            Vec3 look = p.getLookAngle();
            launch(p, new Vec3(look.x * 1.1, 0.9, look.z * 1.1));
            HeroData.tag(p).putLong("leap_start", p.level().getGameTime());
            finish(p, SoundEvents.PLAYER_ATTACK_STRONG, ANIM_LEAP);
        }
    }

    /** Called every tick: finishes the leap move when the player lands. */
    public static void tickLeap(ServerPlayer p) {
        long start = HeroData.tag(p).getLong("leap_start");
        if (start == 0) return;
        long passed = p.level().getGameTime() - start;
        if (passed < 0 || passed > 100) {
            HeroData.tag(p).putLong("leap_start", 0);
        } else if (passed > 6 && p.onGround()) {
            HeroData.tag(p).putLong("leap_start", 0);
            near(p, 6).forEach(e -> hit(p, e, 12, 1.4));
            particles(p, ParticleTypes.EXPLOSION, p.position(), 8, 2.0);
            finish(p, SoundEvents.GENERIC_EXPLODE, ANIM_STRIKE);
        }
    }

    /** Breaks a tunnel in the look direction, never below the feet when looking level. */
    private static void tunnel(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (int i = 1; i <= 10; i++) {
            BlockPos center = BlockPos.containing(p.position().add(look.scale(i)).add(0, 0.1, 0));
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 2, 1))) {
                smash(p, pos.immutable());
            }
        }
    }

    private static void crater(ServerPlayer p) {
        BlockPos feet = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -2, -3), feet.offset(3, -1, 3))) {
            int dx = pos.getX() - feet.getX(), dz = pos.getZ() - feet.getZ();
            if (dx * dx + dz * dz <= 9) smash(p, pos.immutable());
        }
    }

    /** Skips bedrock, obsidian, liquids, chests and protected areas. */
    private static void smash(ServerPlayer p, BlockPos pos) {
        ServerLevel level = (ServerLevel) p.level();
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        if (state.isAir() || hardness < 0 || hardness >= 50 || state.hasBlockEntity()) return;
        if (!p.mayBuild() || !level.mayInteract(p, pos)) return;
        if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, p))) return;
        level.destroyBlock(pos, !p.isCreative(), p);
    }

    private static List<LivingEntity> near(ServerPlayer p, double radius) {
        AABB box = p.getBoundingBox().inflate(radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != p && e.isAlive() && !p.isAlliedTo(e));
    }

    private static void hit(ServerPlayer p, LivingEntity e, float damage, double knockback) {
        e.hurt(p.damageSources().playerAttack(p), damage);
        if (knockback > 0) e.knockback(knockback, p.getX() - e.getX(), p.getZ() - e.getZ());
    }

    private static LivingEntity beam(ServerPlayer p, ParticleOptions particle, double range) {
        Vec3 start = p.getEyePosition();
        Vec3 end = p.pick(range, 0, false).getLocation();
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity e : near(p, range)) {
            if (e.getBoundingBox().inflate(0.4).clip(start, end).isPresent() && e.distanceToSqr(p) < bestDistance) {
                best = e;
                bestDistance = e.distanceToSqr(p);
            }
        }
        line(p, particle, start, best == null ? end : best.position().add(0, best.getBbHeight() / 2, 0));
        return best;
    }

    private static void line(ServerPlayer p, ParticleOptions particle, Vec3 from, Vec3 to) {
        int steps = (int) (from.distanceTo(to) * 2) + 1;
        for (int i = 2; i <= steps; i++) particles(p, particle, from.lerp(to, i / (double) steps), 1, 0);
    }

    private static void particles(ServerPlayer p, ParticleOptions type, Vec3 at, int count, double spread) {
        ((ServerLevel) p.level()).sendParticles(type, at.x, at.y, at.z, count, spread, spread / 2, spread, 0.02);
    }

    private static void launch(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hurtMarked = true;
        p.fallDistance = 0;
        HeroData.tag(p).putLong("safe_until", p.level().getGameTime() + 100);
    }

    private static void effect(LivingEntity e, net.minecraft.world.effect.MobEffect type, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(type, ticks, amplifier));
    }

    private static void sound(ServerPlayer p, SoundEvent s) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void finish(ServerPlayer p, SoundEvent s, int anim) {
        sound(p, s);
        Network.anim(p, anim);
    }
}

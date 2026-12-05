package com.originalheroes;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HeroMod.ID)
public class CommonEvents {

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Network.sync(p);
            if (HeroData.hero(p) == Hero.NONE) Network.openSelect(p);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Network.sync(p);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Network.sync(p);
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer target && e.getEntity() instanceof ServerPlayer watcher) {
            Network.syncTo(target, watcher);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Hero h = HeroData.hero(p);
        Abilities.tickLeap(p);

        // Flight for Surya. Only remove flight that this mod gave.
        boolean granted = HeroData.tag(p).getBoolean("flight_granted");
        if (!p.isCreative() && !p.isSpectator()) {
            if (h == Hero.SURYA && !p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                p.onUpdateAbilities();
                HeroData.tag(p).putBoolean("flight_granted", true);
            } else if (h != Hero.SURYA && granted) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                HeroData.tag(p).putBoolean("flight_granted", false);
            }
        }

        boolean flying = h == Hero.SURYA && p.getAbilities().flying;
        if (flying != HeroData.tag(p).getBoolean("was_flying")) {
            HeroData.tag(p).putBoolean("was_flying", flying);
            Network.sync(p);
        }
        if (flying && p.tickCount % 2 == 0) {
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.5, p.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        }

        if (p.tickCount % 40 == 0) {
            if (h == Hero.VAJRA) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
            if (h == Hero.SURYA) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false));
            if (h == Hero.BEL) p.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 1, true, false));
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Hero h = HeroData.hero(p);
        long safe = HeroData.tag(p).getLong("safe_until");
        if (h == Hero.SURYA || (h == Hero.PRAHARI && p.isShiftKeyDown()) || p.level().getGameTime() < safe) {
            e.setCanceled(true);
        } else if (h == Hero.BEL) {
            e.setDamageMultiplier(0.3F);
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof Player p && !p.level().isClientSide
                && HeroData.hero(p) == Hero.VAJRA && p.getMainHandItem().isEmpty()) {
            e.setAmount(e.getAmount() + 3 + 2 * HeroData.level(p, Hero.VAJRA));
        }
    }

    @SubscribeEvent
    public static void kill(LivingDeathEvent e) {
        if (e.getEntity() instanceof Enemy && e.getSource().getEntity() instanceof ServerPlayer p) {
            Hero h = HeroData.hero(p);
            if (h == Hero.NONE) return;
            boolean before = HeroData.questDone(p, h);
            HeroData.addKill(p, h);
            Network.sync(p);
            if (!before && HeroData.questDone(p, h)) Abilities.showQuest(p);
        }
    }
}

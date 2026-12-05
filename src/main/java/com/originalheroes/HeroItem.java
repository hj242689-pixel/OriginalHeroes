package com.originalheroes;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** level 0 = emblem (become the hero), level 2 or 3 = upgrade core. */
public class HeroItem extends Item {
    private final Hero hero;
    private final int level;

    public HeroItem(Hero hero, int level) {
        super(new Item.Properties().stacksTo(16));
        this.hero = hero;
        this.level = level;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);

        if (level == 0) {
            if (HeroData.hero(sp) == hero) return InteractionResultHolder.fail(stack);
            Abilities.transform(sp, hero);
        } else {
            if (HeroData.hero(sp) != hero || HeroData.level(sp, hero) != level - 1) {
                sp.displayClientMessage(Component.translatable("msg.originalheroes.wrong_core"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!sp.isCreative() && !HeroData.questDone(sp, hero)) {
                Abilities.showQuest(sp);
                return InteractionResultHolder.fail(stack);
            }
            HeroData.levelUp(sp, hero);
            Abilities.playTransform(sp);
            sp.displayClientMessage(Component.translatable("msg.originalheroes.level_up", level), false);
            Network.sync(sp);
        }
        if (!sp.isCreative()) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}

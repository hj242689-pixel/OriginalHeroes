package com.originalheroes;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HeroMod.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HeroMod.ID);
    private static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    static {
        for (Hero h : Hero.values()) {
            if (h == Hero.NONE) continue;
            add(h.id + "_emblem", h, 0);
            add(h.id + "_core_2", h, 2);
            add(h.id + "_core_3", h, 3);
        }
    }

    private static void add(String name, Hero hero, int level) {
        ALL.add(ITEMS.register(name, () -> new HeroItem(hero, level)));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("heroes", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.originalheroes"))
            .icon(() -> new ItemStack(ALL.get(0).get()))
            .displayItems((params, out) -> ALL.forEach(i -> out.accept(i.get())))
            .build());
}

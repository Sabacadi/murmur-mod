package com.murmur;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.GlobalEntityTypeAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(MurmurMod.MODID)
public class MurmurMod {
    public static final String MODID = "murmur";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITIES, MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<EntityType<MurmurEntity>> MURMUR = ENTITIES.register("murmur",
            () -> EntityType.Builder.<MurmurEntity>create(MurmurEntity::new, EntityClassification.CREATURE)
                    .size(0.7F, 0.7F)
                    .trackingRange(10)
                    .build(MODID + ":murmur"));

    public static final RegistryObject<Item> MURMUR_EGG = ITEMS.register("murmur_spawn_egg",
            () -> new ForgeSpawnEggItem(MURMUR, 0xCFE3EE, 0x15151F, new Item.Properties().group(ItemGroup.MISC)));

    public MurmurMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::setup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(new MurmurChat());
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() ->
                GlobalEntityTypeAttributes.put(MURMUR.get(), MurmurEntity.createAttributes().create()));
    }
}

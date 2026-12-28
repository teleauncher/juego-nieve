package com.juego.nieve;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(JuegoNieve.ID)
public class JuegoNieve {
    public static final String ID = "juegonieve";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<EntityType<?>> ENTIDADES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);

    public static final RegistryObject<EntityType<CarritoEntity>> CARRITO = ENTIDADES.register("carrito",
            () -> EntityType.Builder.<CarritoEntity>of(CarritoEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.7F)
                    .clientTrackingRange(10)
                    .build(ID + ":carrito"));

    public static final RegistryObject<Item> ARCO_NIEVE = ITEMS.register("arco_nieve",
            () -> new ArcoNieveItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CARRITO_ITEM = ITEMS.register("carrito",
            () -> new CarritoItem(new Item.Properties().stacksTo(1)));

    public JuegoNieve() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTIDADES.register(bus);
        bus.addListener(this::pestanas);
        Red.registrar();
    }

    private void pestanas(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(ARCO_NIEVE);
            e.accept(CARRITO_ITEM);
        }
    }
}

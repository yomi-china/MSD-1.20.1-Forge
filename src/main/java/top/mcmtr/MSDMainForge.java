package top.mcmtr;

import mtr.CreativeModeTabs;
import mtr.Registry;
import mtr.RegistryObject;
import mtr.item.ItemWithCreativeTabBase;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.RegistryUtilities;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.launch.MixinBootstrap;
import top.mcmtr.mappings.ForgeUtilities;

import java.lang.reflect.Method;

@Mod(MSDMain.MOD_ID)
public class MSDMainForge {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MSDMain.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MSDMain.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MSDMain.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MSDMain.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MSDMain.MOD_ID);

    public MSDMainForge() {
        final IEventBus eventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeUtilities.registerModEventBus(MSDMain.MOD_ID, eventBus);
        MinecraftForge.EVENT_BUS.addListener(this::onClientSetup);

        MixinBootstrap.init();
        org.spongepowered.asm.mixin.Mixins.addConfiguration("msd.mixins.json");

        ITEMS.register(eventBus);
        BLOCKS.register(eventBus);
        BLOCK_ENTITY_TYPES.register(eventBus);
        SOUND_EVENTS.register(eventBus);
        ENTITY_TYPES.register(eventBus);

        MSDMain.init(
                MSDMainForge::registerItem,
                MSDMainForge::registerBlock,
                MSDMainForge::registerBlock,
                MSDMainForge::registerBlockEntityType,
                MSDMainForge::registerEntityType,
                MSDMainForge::registerSoundEvent
        );

        eventBus.register(MTRForgeRegistry.class);
    }

    private static void registerItem(String path, RegistryObject<Item> item) {
        ITEMS.register(path, () -> {
            final Item itemObject = item.get();
            if (itemObject instanceof ItemWithCreativeTabBase) {
                Registry.registerCreativeModeTab(((ItemWithCreativeTabBase) itemObject).creativeModeTab.resourceLocation, itemObject);
            } else if (itemObject instanceof ItemWithCreativeTabBase.ItemPlaceOnWater) {
                Registry.registerCreativeModeTab(((ItemWithCreativeTabBase.ItemPlaceOnWater) itemObject).creativeModeTab.resourceLocation, itemObject);
            }
            return itemObject;
        });
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        // 在客户端设置完成后调用调试方法
        event.enqueueWork(() -> {
            printRenderMethodInfo();
        });
    }

    // 临时调试方法
    public static void printRenderMethodInfo() {
        try {
            System.out.println("=== 开始分析 RenderTrains 方法 ===");
            Method[] methods = mtr.render.RenderTrains.class.getDeclaredMethods();
            for (Method method : methods) {
                if (method.getName().contains("render")) {
                    System.out.println("找到render方法: " + method.getName());
                    System.out.println("修饰符: " + java.lang.reflect.Modifier.toString(method.getModifiers()));
                    System.out.println("参数数量: " + method.getParameterCount());
                    System.out.println("参数类型: " + java.util.Arrays.toString(method.getParameterTypes()));
                    System.out.println("返回类型: " + method.getReturnType());
                    System.out.println("---");
                }
            }
            System.out.println("=== 分析完成 ===");
        } catch (Exception e) {
            System.out.println("调试方法出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private static void registerBlock(String path, RegistryObject<Block> block) {
        BLOCKS.register(path, block::get);
    }

    private static void registerBlock(String path, RegistryObject<Block> block, CreativeModeTabs.Wrapper creativeModeTabWrapper) {
        registerBlock(path, block);
        ITEMS.register(path, () -> {
            final BlockItem blockItem = new BlockItem(block.get(), RegistryUtilities.createItemProperties(creativeModeTabWrapper::get));
            Registry.registerCreativeModeTab(creativeModeTabWrapper.resourceLocation, blockItem);
            return blockItem;
        });
    }

    private static void registerBlockEntityType(String path, RegistryObject<? extends BlockEntityType<? extends BlockEntityMapper>> blockEntityType) {
        BLOCK_ENTITY_TYPES.register(path, blockEntityType::get);
    }

    private static void registerSoundEvent(String path, SoundEvent soundEvent) {
        SOUND_EVENTS.register(path, () -> soundEvent);
    }

    private static void registerEntityType(String path, RegistryObject<? extends EntityType<? extends Entity>> entityType) {
        ENTITY_TYPES.register(path, entityType::get);
    }

    private static class MTRForgeRegistry {
        @SubscribeEvent
        public static void onClientSetupEvent(FMLClientSetupEvent event) {
            MSDMainClient.init();
            event.enqueueWork(MSDMainClient::registerItemModelPredicates);
        }
    }
}
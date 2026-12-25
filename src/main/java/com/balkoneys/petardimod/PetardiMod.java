package com.balkoneys.petardimod;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;

@Mod(modid = PetardiMod.MODID, name = PetardiMod.NAME, version = PetardiMod.VERSION)
@Mod.EventBusSubscriber(modid = PetardiMod.MODID)
public class PetardiMod {
    public static final String MODID = "petardimod";
    public static final String NAME = "Petardi Mod";
    public static final String VERSION = "1.1";

    // Отдельная вкладка в креативе
    public static final CreativeTabs PETARDI_TAB = new CreativeTabs("petardi_tab") {
        @Override
        public ItemStack getTabIconItem() {
            return new ItemStack(KORSAR);
        }
    };

    // Параметры: (имя, задержка_в_тиках, сила_взрыва, громкость, высота_тона, взрыв_при_ударе)
    public static final Item DEBILKA = new ItemPetarda("debilka", 0, 0.8F, 0.7F, 1.8F, true);
    public static final Item KORSAR = new ItemPetarda("korsar", 60, 1.5F, 1.5F, 1.2F, false);
    public static final Item DURYNDA = new ItemPetarda("durynda", 80, 3.2F, 4.0F, 0.7F, false);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        EntityRegistry.registerModEntity(new ResourceLocation(MODID, "petarda_entity"), EntityPetarda.class, "petarda_entity", 1, this, 64, 10, true);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(DEBILKA, KORSAR, DURYNDA);
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        registerModel(DEBILKA);
        registerModel(KORSAR);
        registerModel(DURYNDA);
    }

    @SideOnly(Side.CLIENT)
    private static void registerModel(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }

    public static class ItemPetarda extends Item {
        private final int fuse;
        private final float power;
        private final float volume;
        private final float pitch;
        private final boolean impact;

        public ItemPetarda(String name, int fuse, float power, float volume, float pitch, boolean impact) {
            setUnlocalizedName(MODID + "." + name);
            setRegistryName(name);
            setCreativeTab(PETARDI_TAB);
            this.fuse = fuse;
            this.power = power;
            this.volume = volume;
            this.pitch = pitch;
            this.impact = impact;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
            ItemStack stack = player.getHeldItem(hand);
            if (!player.capabilities.isCreativeMode) {
                stack.shrink(1);
            }
            world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
            if (!world.isRemote) {
                EntityPetarda entity = new EntityPetarda(world, player, fuse, power, volume, pitch, impact);
                entity.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, 1.2F, 1.0F);
                world.spawnEntity(entity);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
    }

    public static class EntityPetarda extends EntityThrowable {
        private int fuse = 60;
        private float power = 1.5F;
        private float volume = 1.5F;
        private float pitch = 1.0F;
        private boolean impact = false;

        public EntityPetarda(World world) { super(world); }

        public EntityPetarda(World world, EntityPlayer thrower, int fuse, float power, float volume, float pitch, boolean impact) {
            super(world, thrower);
            this.fuse = fuse;
            this.power = power;
            this.volume = volume;
            this.pitch = pitch;
            this.impact = impact;
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (world.isRemote) {
                world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, posX, posY + 0.2, posZ, 0, 0.05, 0);
                world.spawnParticle(EnumParticleTypes.FLAME, posX, posY + 0.2, posZ, 0, 0.02, 0);
            }
            if (!impact && fuse-- <= 0) {
                explode();
            }
        }

        @Override
        protected void onImpact(RayTraceResult result) {
            if (impact) {
                explode();
            } else {
                this.motionX *= 0.2;
                this.motionY = 0;
                this.motionZ *= 0.2;
            }
        }

        private void explode() {
            if (!world.isRemote) {
                // Визуал и урон без разрушения блоков
                world.newExplosion(this, posX, posY, posZ, power, false, false);
                // Свой звук с нужной громкостью и тоном
                world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, volume, pitch);
                setDead();
            }
        }
    }
}

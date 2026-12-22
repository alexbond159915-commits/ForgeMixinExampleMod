package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

final class AcetyleneTorch extends ItemBase {
    AcetyleneTorch() {
        super("acetylene_torch",ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
        setMaxDamage(128);
    }

    private static EnumActionResult message(EntityPlayer player,String key) {
        player.sendStatusMessage(new TextComponentTranslation("plant.weld."+key),true);
        return EnumActionResult.SUCCESS;
    }

    @Override public EnumActionResult onItemUse(EntityPlayer player,World world,BlockPos pos,
            EnumHand hand,EnumFacing side,float x,float y,float z) {
        IBlockState state=world.getBlockState(pos);
        if (state.getBlock()!=Geology.joint) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        ItemStack tool=player.getHeldItem(hand);
        if (player.isSpectator() || !world.isBlockModifiable(player,pos) || !player.canPlayerEdit(pos,side,tool))
            return EnumActionResult.FAIL;
        if (state.getValue(BlockWeldJoint.WELDED)) return message(player,"done");
        if (!MachineLayout.jointInPlan(world,pos)) return message(player,"position");
        ItemStack charge=ItemStack.EMPTY;
        if (!player.capabilities.isCreativeMode) {
            for (int i=0;i<player.inventory.getSizeInventory();i++) {
                ItemStack stack=player.inventory.getStackInSlot(i);
                if (Programs.is(stack,"acetylene_charge")) { charge=stack; break; }
            }
            if (charge.isEmpty()) return message(player,"fuel");
        }
        if (!world.setBlockState(pos,state.withProperty(BlockWeldJoint.WELDED,true),3))
            return EnumActionResult.FAIL;
        if (!player.capabilities.isCreativeMode) {
            charge.shrink(1);
            tool.damageItem(1,player);
            player.inventory.markDirty();
        }
        world.playSound(null,pos,SoundEvents.BLOCK_FIRE_EXTINGUISH,SoundCategory.BLOCKS,.45F,1.35F);
        if (world instanceof WorldServer)
            ((WorldServer)world).spawnParticle(EnumParticleTypes.FIREWORKS_SPARK,
                    pos.getX()+x,pos.getY()+y,pos.getZ()+z,16,.12,.12,.12,.045);
        if (!(player.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() instanceof WeldingGoggles)) {
            player.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS,160,0));
            return message(player,"eyes");
        }
        return message(player,"success");
    }
}

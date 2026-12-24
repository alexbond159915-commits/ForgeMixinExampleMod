package com.example.examplemod.logistics;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockContainerBase;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID)
public final class BlockBelt extends BlockContainerBase {
    public enum Kind { CONVEYOR, EXTRACTOR, INSERTER, SPLITTER }
    static final PropertyDirection FACING=PropertyDirection.create("facing",EnumFacing.Plane.HORIZONTAL);
    private static final AxisAlignedBB DECK=new AxisAlignedBB(0,0,0,1,.375,1);
    final Kind kind;

    public static void register() {
        for (Kind k:Kind.values()) new BlockBelt(k);
    }

    private BlockBelt(Kind k) {
        super(Material.IRON,k.name().toLowerCase(java.util.Locale.ROOT),ExampleMod.MACHINES_TAB);
        kind=k;
        setLightOpacity(0);
        setHardness(2.2F);
        setResistance(5F);
        setSoundType(SoundType.METAL);
        setDefaultState(blockState.getBaseState().withProperty(FACING,EnumFacing.NORTH));
    }

    @Override public TileEntity createNewTileEntity(World w,int meta) { return new TileBelt(); }
    @Override public EnumBlockRenderType getRenderType(IBlockState state) { return EnumBlockRenderType.MODEL; }
    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this,FACING); }
    @Override public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING,EnumFacing.byHorizontalIndex(meta&3));
    }
    @Override public int getMetaFromState(IBlockState s) { return s.getValue(FACING).getHorizontalIndex(); }
    @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing side,float x,float y,
                                                     float z,int meta,EntityLivingBase actor) {
        return getDefaultState().withProperty(FACING,actor.getHorizontalFacing());
    }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public AxisAlignedBB getBoundingBox(IBlockState state,IBlockAccess w,BlockPos p) { return DECK; }
    @Override public boolean hasComparatorInputOverride(IBlockState state) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s,World w,BlockPos p) {
        TileEntity te=w.getTileEntity(p);
        return te instanceof TileBelt && !((TileBelt)te).cargo().isEmpty()?15:0;
    }

    @Override public boolean onBlockActivated(World w,BlockPos p,IBlockState s,EntityPlayer player,EnumHand hand,
                                               EnumFacing side,float x,float y,float z) {
        ItemStack held=player.getHeldItem(hand);
        if (held.getItem() instanceof ItemBlock && ((ItemBlock)held.getItem()).getBlock() instanceof BlockBelt)
            return false;
        if (!w.isRemote && !player.isSpectator()) {
            TileEntity tile=w.getTileEntity(p);
            if (tile instanceof TileBelt) ((TileBelt)tile).interact(player,hand,s,kind);
        }
        return true;
    }

    @Override public void onEntityCollision(World w,BlockPos p,IBlockState s,Entity e) {
        if (w.isRemote || kind!=Kind.CONVEYOR || !(e instanceof EntityItem) || e.isDead || e.posY<p.getY()+.35) return;
        EntityItem item=(EntityItem)e;
        TileEntity tile=w.getTileEntity(p);
        if (tile instanceof TileBelt && ((TileBelt)tile).receive(item.getItem(),EnumFacing.UP)) item.setDead();
    }

    // Loose stacks can wait on a stopped or occupied deck. Recheck after five seconds
    // instead of making them immortal when carried off the conveyor.
    @SubscribeEvent public static void onExpire(ItemExpireEvent event) {
        EntityItem item=event.getEntityItem();
        BlockPos at=new BlockPos(item);
        if (item.world.isRemote || !item.world.isBlockLoaded(at)) return;
        if (item.world.getBlockState(at).getBlock() instanceof BlockBelt
                && Math.abs(item.posY-at.getY()-.375)<.06) {
            event.setExtraLife(100);
            event.setCanceled(true);
        }
    }

    @Override public void breakBlock(World w,BlockPos p,IBlockState state) {
        TileEntity tile=w.getTileEntity(p);
        if (!w.isRemote && tile instanceof TileBelt) {
            ItemStack stack=((TileBelt)tile).take();
            if (!stack.isEmpty()) InventoryHelper.spawnItemStack(w,p.getX(),p.getY(),p.getZ(),stack);
        }
        super.breakBlock(w,p,state);
    }
}

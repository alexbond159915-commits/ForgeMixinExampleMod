package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockBase;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Removable hardware. Fluid, inventory and processing belong to the controller below. */
final class BlockReactorPart extends BlockBase {
    private static final PropertyBool ASSEMBLED=PropertyBool.create("assembled");
    private final Set<BlockPos> offsets=new LinkedHashSet<>();

    BlockReactorPart(String id,char part) {
        super(Material.IRON,id,ExampleMod.MACHINES_TAB);
        setDefaultState(blockState.getBaseState().withProperty(ASSEMBLED,false));
        // Only possible controller offsets for this specific block, never an area scan.
        BlockPos origin=new BlockPos(0,0,0);
        for (MachineLayout layout:MachineLayout.values())
            for (MachineLayout.Cell cell:layout.cells) if (cell.symbol==part)
                for (EnumFacing face:EnumFacing.Plane.HORIZONTAL) offsets.add(cell.at(origin,face));
        setLightOpacity(0);
        setHardness(4F);
        setResistance(6F);
        setHarvestLevel("pickaxe",1);
        setSoundType(SoundType.METAL);
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this,ASSEMBLED); }
    @Override public int getMetaFromState(IBlockState state) { return 0; }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState(); }

    // Chunk builders read only the model published by the client tick. No world
    // references or part ownership survive in a static cache or in save data.
    @Override public IBlockState getActualState(IBlockState state,IBlockAccess view,BlockPos pos) {
        if (view instanceof World && !((World)view).isRemote) return state;
        for (BlockPos offset:offsets) {
            BlockPos core=pos.add(-offset.getX(),-offset.getY(),-offset.getZ());
            if (view instanceof World && !((World)view).isBlockLoaded(core)) continue;
            if (!(view.getBlockState(core).getBlock() instanceof BlockPlant)) continue;
            TileEntity tile=view.getTileEntity(core);
            if (tile instanceof TilePlant && ((TilePlant)tile).covers(pos,this))
                return state.withProperty(ASSEMBLED,true);
        }
        return state.withProperty(ASSEMBLED,false);
    }

    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (player.isSneaking()) return false;
        BlockPos base=ReactorStructure.controller(world,pos);
        if (base==null) return false;
        if (!world.isRemote && !player.isSpectator())
            player.openGui(ExampleMod.INSTANCE,ExampleMod.GUI_PLANT,world,base.getX(),base.getY(),base.getZ());
        return true;
    }
}

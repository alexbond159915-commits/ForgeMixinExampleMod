package com.example.examplemod.logistics;

import com.example.examplemod.plant.Plant;
import com.example.examplemod.plant.TilePlant;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import static com.example.examplemod.logistics.BlockBelt.Kind.*;
import static com.example.examplemod.logistics.BlockBelt.FACING;

/** The stack belongs to exactly one tile. Never move an EntityItem between belts. */
public final class TileBelt extends TileEntity implements ITickable {
    private static final int TRAVEL=8;
    private ItemStack stack=ItemStack.EMPTY, sample=ItemStack.EMPTY;
    private EnumFacing arrival=EnumFacing.UP;
    // Provenance is carried by the belt, never by tradeable ItemStack NBT.
    private Plant producer;
    private BlockPos origin;
    private boolean right;
    private int age, nextSlot;
    private long received=Long.MIN_VALUE;

    public ItemStack cargo() { return stack; }
    public EnumFacing arrival() { return arrival; }
    public EnumFacing outlet() {
        IBlockState state=world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockBelt)) return EnumFacing.UP;
        EnumFacing front=state.getValue(FACING);
        if (((BlockBelt)state.getBlock()).kind!=SPLITTER) return front;
        return (sample.isEmpty()?right:!matches(stack))?front.rotateY():front.rotateYCCW();
    }

    public float position(float partial) { return Math.min(1F,(age+partial)/TRAVEL); }

    private void changed() {
        markDirty();
        IBlockState s=world.getBlockState(pos);
        world.notifyBlockUpdate(pos,s,s,2);
        world.updateComparatorOutputLevel(pos,s.getBlock());
    }

    private boolean matches(ItemStack item) {
        return sample.isEmpty() || (ItemStack.areItemsEqual(sample,item) && ItemStack.areItemStackTagsEqual(sample,item));
    }

    ItemStack take() {
        ItemStack old=stack;
        stack=ItemStack.EMPTY;
        producer=null;
        origin=null;
        return old;
    }

    void interact(EntityPlayer player,EnumHand hand,IBlockState state,BlockBelt.Kind kind) {
        ItemStack held=player.getHeldItem(hand);
        if (player.isSneaking() && held.isEmpty()) {
            if (!stack.isEmpty()) player.setHeldItem(hand,take());
            else {
                sample=ItemStack.EMPTY;
                player.sendStatusMessage(new TextComponentTranslation("belt.clear"),true);
            }
            changed();
        } else if (held.isEmpty()) {
            world.setBlockState(pos,state.withProperty(FACING,state.getValue(FACING).rotateY()),3);
        } else if (kind==SPLITTER || kind==EXTRACTOR) {
            sample=held.copy();
            sample.setCount(1);
            player.sendStatusMessage(new TextComponentTranslation(kind==SPLITTER?"belt.sort":"belt.pull",sample.getDisplayName()),true);
            changed();
        } else if (receive(held,EnumFacing.UP)) {
            player.setHeldItem(hand,ItemStack.EMPTY);
        }
    }

    boolean receive(ItemStack offered,EnumFacing from) {
        return receive(offered,from,null,null);
    }

    private boolean receive(ItemStack offered,EnumFacing from,Plant source,BlockPos at) {
        if (offered.isEmpty() || !stack.isEmpty() || isInvalid() || world.isBlockPowered(pos)) return false;
        IBlockState s=world.getBlockState(pos);
        if (!(s.getBlock() instanceof BlockBelt)) return false;
        BlockBelt.Kind kind=((BlockBelt)s.getBlock()).kind;
        EnumFacing front=s.getValue(FACING);
        if (kind==EXTRACTOR || front==from || (kind==SPLITTER && from!=front.getOpposite())) return false;
        accept(offered.copy(),from,source,at);
        return true;
    }

    private void accept(ItemStack item,EnumFacing from,Plant source,BlockPos at) {
        producer=source;
        origin=at;
        stack=item;
        age=0;
        arrival=from;
        received=world.getTotalWorldTime();
        changed();
    }

    private TileEntity neighbour(EnumFacing dir) {
        BlockPos at=pos.offset(dir);
        if (!world.isBlockLoaded(at)) return null;
        TileEntity tile=world.getTileEntity(at);
        return tile==null || tile.isInvalid()?null:tile;
    }

    private IItemHandler port(EnumFacing dir) {
        TileEntity te=neighbour(dir);
        return te==null?null:te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,dir.getOpposite());
    }

    private void extract(EnumFacing back) {
        IItemHandler inv=port(back);
        if (inv==null || inv.getSlots()==0) return;
        int n=inv.getSlots();
        // Round-robin across outputs. Bound the work even for very large inventories.
        for (int i=0;i<Math.min(n,32);i++) {
            int slot=Math.floorMod(nextSlot,n);
            nextSlot=(slot+1)%n;
            ItemStack test=inv.extractItem(slot,8,true);
            if (test.isEmpty() || !matches(test)) continue;
            ItemStack result=inv.extractItem(slot,8,false);
            if (!result.isEmpty()) {
                TileEntity source=neighbour(back);
                TilePlant plant=source instanceof TilePlant?(TilePlant)source:null;
                accept(result,back,plant==null?null:plant.kind(),plant==null?null:plant.getPos());
            }
            return;
        }
    }

    @Override public void update() {
        if (world.isRemote) {
            if (!stack.isEmpty() && age<TRAVEL && !world.isBlockPowered(pos)) age++;
            return;
        }
        if (received==world.getTotalWorldTime()) return;
        IBlockState state=world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockBelt)) return;
        BlockBelt.Kind kind=((BlockBelt)state.getBlock()).kind;
        EnumFacing front=state.getValue(FACING);
        if (stack.isEmpty()) {
            if (kind==EXTRACTOR && (world.getTotalWorldTime()&3)==0 && !world.isBlockPowered(pos)) extract(front.getOpposite());
            return;
        }
        if (world.isBlockPowered(pos)) return;
        if (age<TRAVEL && ++age<TRAVEL) return;
        // Limit retries when waiting for a full inventory or a missing belt.
        if (age==TRAVEL) age++;
        else if ((world.getTotalWorldTime()&3)!=0) return;
        if (kind==INSERTER) {
            IItemHandler inv=port(front);
            if (inv==null) return;
            TileEntity target=neighbour(front);
            ItemStack rest=target instanceof TilePlant && ((TilePlant)target).kind()==Plant.SERIES_WORKS
                    ? ((TilePlant)target).deliver(stack.copy(),producer,origin)
                    : ItemHandlerHelper.insertItemStacked(inv,stack.copy(),false);
            if (rest.getCount()==stack.getCount()) return;
            stack=rest;
        } else {
            boolean split=kind==SPLITTER;
            boolean alternate=split && sample.isEmpty();
            EnumFacing dir=outlet();
            TileEntity next=neighbour(dir);
            if (!(next instanceof TileBelt)) return;
            ItemStack send=stack.copy();
            if (alternate) send.setCount(1);
            // Do not skip a blocked branch. An odd item is balanced on the next batch.
            if (!((TileBelt)next).receive(send,dir.getOpposite(),producer,origin)) return;
            stack.shrink(send.getCount());
            if (stack.isEmpty()) stack=ItemStack.EMPTY;
            if (alternate) right=!right;
        }
        changed();
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (!stack.isEmpty()) tag.setTag("Cargo",stack.writeToNBT(new NBTTagCompound()));
        if (!stack.isEmpty() && producer!=null && origin!=null) {
            tag.setString("Producer",producer.id);
            tag.setLong("Origin",origin.toLong());
        }
        if (!sample.isEmpty()) tag.setTag("Sample",sample.writeToNBT(new NBTTagCompound()));
        tag.setBoolean("Right",right);
        tag.setInteger("AgeTicks",age);
        tag.setInteger("NextSlot",nextSlot);
        tag.setInteger("Entry",arrival.getIndex());
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        stack=new ItemStack(tag.getCompoundTag("Cargo"));
        producer=null;
        origin=null;
        if (!stack.isEmpty() && tag.hasKey("Origin",4)) {
            String id=tag.getString("Producer");
            for (Plant p:Plant.values()) if (p.id.equals(id)) {
                producer=p;
                origin=BlockPos.fromLong(tag.getLong("Origin"));
                break;
            }
        }
        sample=new ItemStack(tag.getCompoundTag("Sample"));
        right=tag.getBoolean("Right");
        age=Math.max(0,Math.min(TRAVEL,tag.getInteger("AgeTicks")));
        nextSlot=tag.getInteger("NextSlot");
        arrival=EnumFacing.byIndex(tag.getInteger("Entry"));
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos,0,getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager m,SPacketUpdateTileEntity packet) { readFromNBT(packet.getNbtCompound()); }
}

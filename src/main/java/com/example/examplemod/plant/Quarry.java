package com.example.examplemod.plant;

import com.example.examplemod.init.ModBlocks;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

import static com.example.examplemod.plant.TilePlant.*;

/** One finite survey below the controller. Never generate a chunk or mine a tile entity. */
public final class Quarry {
    public static final int BUFFER=2000000, SLOTS=10;
    public static final int WAIT_CHUNK=50, FINISHED=51, BLOCKED=52, CLEARANCE=53;
    // Prefix of a clockwise spiral, in world coordinates (north is -Z).
    private static final int[] DX={0,1,1,0,-1,-1,-1,0,1}, DZ={0,0,1,1,1,0,-1,-1,-1};
    private static final int[] COST={160,480,1280};
    private static final Mineral[] MINERALS=Mineral.values();
    private static final int TYPES=12+MINERALS.length;
    int chunks=1, speed, filter, cursor, drilled, skipped, boost;
    private int work;
    private boolean recharging;

    public static Block ore(int id) {
        switch (id) {
            case 0: return null;
            case 1: return Blocks.IRON_ORE;
            case 2: return ModBlocks.COPPER_ORE;
            case 3: return Blocks.COAL_ORE;
            case 4: return Blocks.GOLD_ORE;
            case 5: return Blocks.REDSTONE_ORE;
            case 6: return Blocks.LAPIS_ORE;
            case 7: return Blocks.DIAMOND_ORE;
            case 8: return Blocks.EMERALD_ORE;
            case 9: return Blocks.QUARTZ_ORE;
            case 10: return ModBlocks.WITHERITE_ORE;
            case 11: return Geology.borax;
            default: return MINERALS[id-12].ore;
        }
    }

    private boolean matches(Block block) {
        if (block==Blocks.LIT_REDSTONE_ORE) block=Blocks.REDSTONE_ORE;
        if (filter!=0) return ore(filter)==block;
        if (block==Blocks.AIR || block==Blocks.STONE || block==Blocks.NETHERRACK) return false;
        for (int i=1;i<TYPES;i++) if (ore(i)==block) return true;
        return false;
    }

    public static int cost(int chunks,int speed) { return chunks*COST[speed]; }
    public static int total(BlockPos core,int chunks) { return core.getY()*256*chunks; }
    public static BlockPos target(BlockPos core,int cursor) {
        int section=cursor/(256*core.getY());
        return new BlockPos((core.getX()&~15)+16*DX[section]+(cursor&15),
                core.getY()-1-((cursor>>8)%core.getY()),
                (core.getZ()&~15)+16*DZ[section]+((cursor>>4)&15));
    }

    boolean configure(int id) {
        switch (id) {
            case 1: case 2: filter=Math.floorMod(filter+(id==1?-1:1),TYPES); break;
            case 3: case 4: chunks=1+Math.floorMod(chunks-1+(id==3?-1:1),9); break;
            case 5: speed=(speed+1)%3; return true;
            case 6: break;
            default: return false;
        }
        cursor=work=drilled=skipped=0;
        return true;
    }

    int tick(TilePlant unit) {
        WorldServer w=(WorldServer)unit.getWorld();
        BlockPos core=unit.getPos();
        int end=total(core,chunks);
        if (cursor>=end) return FINISHED;
        if (!w.isBlockLoaded(target(core,cursor))) return WAIT_CHUNK;
        ItemStackHandler inv=unit.inventory;
        // Reserve an empty slot before rolling drops. Never spend power against a full buffer.
        int free=1;
        while (free<SLOTS && !inv.getStackInSlot(free).isEmpty()) free++;
        if (free==SLOTS) return FULL;
        int draw=cost(chunks,speed);
        // Accumulate a second of work after a brownout to avoid rapid on/off packets.
        if (recharging && unit.energy()<draw*20) return POWER;
        if (!unit.spend(draw)) { recharging=true; return POWER; }
        recharging=false;
        int steps=1<<speed;
        int limit=Math.min(end,cursor+32*steps);
        while (cursor<limit) {
            BlockPos p=target(core,cursor);
            if (!w.isBlockLoaded(p)) break;
            IBlockState state=w.getBlockState(p);
            if (!matches(state.getBlock())) {
                work=0;
                cursor++;
                continue;
            }
            boolean pulse=boost>0 || Programs.is(inv.getStackInSlot(0),"pulse_charge");
            work+=steps*(pulse?2:1);
            if (work<48) return RUN;
            int result=mine(w,p,state,inv);
            if (result==FULL) { work=48; unit.markDirty(); return FULL; }
            work=0;
            cursor++;
            if (result==BLOCKED) {
                skipped++;
                unit.markDirty();
                return BLOCKED;
            }
            drilled++;
            if (pulse) {
                if (boost==0) {
                    inv.extractItem(0,1,false);
                    boost=16;
                    w.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL,core.getX()+.5,core.getY()+1.25,core.getZ()+.5,6,.24,.1,.24,.025);
                }
                boost--;
            }
            return RUN;
        }
        return RUN;
    }

    private int mine(WorldServer w,BlockPos p,IBlockState state,ItemStackHandler inv) {
        Block block=state.getBlock();
        // Forge 1.12 caches fake players by profile, not dimension.
        GameProfile profile=new GameProfile(new UUID(0xc8f55132df3543caL,0xa9d30d0a00000000L |
                (w.provider.getDimension() & 0xffffffffL)),"[Quarry]");
        FakePlayer miner=FakePlayerFactory.get(w,profile);
        miner.setPosition(p.getX()+.5,p.getY()+.5,p.getZ()+.5);
        if (!w.getWorldBorder().contains(p) || block.hasTileEntity(state) || w.getTileEntity(p)!=null
                || state.getBlockHardness(w,p)<0 || !block.canEntityDestroy(state,w,p,miner)
                || w.getMinecraftServer().isBlockProtected(w,p,miner)
                || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w,p,state,miner))) return BLOCKED;

        NonNullList<ItemStack> drops=NonNullList.create();
        block.getDrops(drops,w,p,state,0);
        float chance=ForgeEventFactory.fireBlockHarvesting(drops,w,p,state,0,1F,false,miner);
        ItemStackHandler after=new ItemStackHandler(SLOTS-1);
        for (int i=1;i<SLOTS;i++) after.setStackInSlot(i-1,inv.getStackInSlot(i).copy());
        for (ItemStack drop:drops) {
            if (drop.isEmpty() || (chance<1 && w.rand.nextFloat()>=chance)) continue;
            if (!ItemHandlerHelper.insertItemStacked(after,drop.copy(),false).isEmpty()) return FULL;
        }
        // Recheck after callbacks. No world drops and no XP entities are created.
        if (w.getBlockState(p)!=state || !w.setBlockState(p,Blocks.AIR.getDefaultState(),w.isAreaLoaded(p,1)?3:2)) return BLOCKED;
        for (int i=1;i<SLOTS;i++) inv.setStackInSlot(i,after.getStackInSlot(i-1));
        return RUN;
    }

    void save(NBTTagCompound tag) {
        tag.setBoolean("Recharging",recharging);
        tag.setInteger("Chunks",chunks);
        tag.setInteger("Speed",speed);
        tag.setInteger("Ore",filter);
        tag.setInteger("Cursor",cursor);
        tag.setInteger("Work",work);
        tag.setInteger("Mined",drilled);
        tag.setInteger("Skipped",skipped);
        tag.setInteger("Pulse",boost);
    }

    void load(NBTTagCompound tag) {
        recharging=tag.getBoolean("Recharging");
        chunks=Math.max(1,Math.min(9,tag.getInteger("Chunks")));
        speed=Math.max(0,Math.min(2,tag.getInteger("Speed")));
        filter=Math.max(0,Math.min(TYPES-1,tag.getInteger("Ore")));
        cursor=Math.max(0,tag.getInteger("Cursor"));
        work=Math.max(0,Math.min(48,tag.getInteger("Work")));
        drilled=Math.max(0,tag.getInteger("Mined"));
        skipped=Math.max(0,tag.getInteger("Skipped"));
        boost=Math.max(0,Math.min(16,tag.getInteger("Pulse")));
    }
}

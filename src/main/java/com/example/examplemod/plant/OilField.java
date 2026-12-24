package com.example.examplemod.plant;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** One productive chunk per 4 x 4 cell. Only withdrawals need saving, even in old worlds. */
public final class OilField extends WorldSavedData {
    private static final String KEY="examplemod_petroleum";
    private static final int CAPACITY=2048000;
    private final Map<String,Integer> stocks=new HashMap<>();

    public OilField(String name) { super(name); }

    private static OilField data(World world) {
        MapStorage storage=world.getPerWorldStorage();
        OilField field=(OilField)storage.getOrLoadData(OilField.class,KEY);
        if (field==null) {
            field=new OilField(KEY);
            storage.setData(KEY,field);
        }
        return field;
    }

    private static int spot(World w,int x,int z) {
        long seed=w.getSeed() ^ (x*341873128712L) ^ (z*132897987541L);
        return new Random(seed+0x3D75C928L).nextInt(16);
    }

    private static String key(BlockPos p) { return (p.getX()>>4)+"_"+(p.getZ()>>4); }

    static int remaining(World w,BlockPos p) {
        if (w.isRemote || w.provider.getDimension()!=0) return 0;
        int x=p.getX()>>4,z=p.getZ()>>4;
        if (((x&3)+4*(z&3))!=spot(w,x>>2,z>>2)) return 0;
        return data(w).stocks.getOrDefault(key(p),CAPACITY);
    }

    static boolean draw(World w,BlockPos p,int amount) {
        int stock=remaining(w,p);
        if (amount<=0 || stock<amount) return false;
        OilField field=data(w);
        field.stocks.put(key(p),stock-amount);
        field.markDirty();
        return true;
    }

    static BlockPos survey(World w,BlockPos p) {
        int gx=p.getX()>>6,gz=p.getZ()>>6;
        BlockPos best=null;
        long distance=Long.MAX_VALUE;
        for (int x=gx-3;x<=gx+3;x++) for (int z=gz-3;z<=gz+3;z++) {
            int offset=spot(w,x,z);
            int bx=x*64+(offset&3)*16+8,bz=z*64+(offset>>2)*16+8;
            BlockPos center=new BlockPos(bx,p.getY(),bz);
            if (remaining(w,center)<=0) continue;
            if (key(center).equals(key(p))) return center;
            long d=(long)(bx-p.getX())*(bx-p.getX())+(long)(bz-p.getZ())*(bz-p.getZ());
            if (d<distance) { best=center; distance=d; }
        }
        return best;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        stocks.clear();
        for (String id:tag.getKeySet()) stocks.put(id,Math.max(0,Math.min(CAPACITY,tag.getInteger(id))));
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        stocks.forEach(tag::setInteger);
        return tag;
    }
}

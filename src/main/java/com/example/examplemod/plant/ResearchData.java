package com.example.examplemod.plant;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** Server-owned ledger of completed sets. Shared by machines and dimensions of this save. */
public final class ResearchData extends WorldSavedData {
    private static final String KEY="examplemod_synthesis";
    private final int[] completed=new int[Technology.TREE.length];
    private final int[] production=new int[FactoryOrder.ALL.length];
    private int finished;

    public ResearchData(String name) { super(name); }

    static ResearchData get(World world) {
        if (world.isRemote) throw new IllegalStateException("Research is server-owned");
        MapStorage storage=world.getMapStorage();
        ResearchData data=(ResearchData)storage.getOrLoadData(ResearchData.class,KEY);
        if (data==null) {
            data=new ResearchData(KEY);
            storage.setData(KEY,data);
        }
        return data;
    }

    int count(Technology tech) { return completed[tech.ordinal()]; }
    boolean done(Technology tech) { return count(tech)>=tech.sets; }
    int batches(FactoryOrder order) { return order==null?0:production[order.ordinal()]; }

    void record(FactoryOrder order) {
        if (batches(order)>=order.target) return;
        production[order.ordinal()]++;
        markDirty();
    }

    boolean canStudy(Technology tech) {
        return !done(tech) && tech.eligible(finished,count(tech),batches(tech.order()));
    }

    boolean completeSet(Technology tech) {
        if (!canStudy(tech)) return false;
        if (++completed[tech.ordinal()]==tech.sets) finished|=1<<tech.ordinal();
        markDirty();
        return true;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        finished=0;
        for (FactoryOrder order:FactoryOrder.ALL)
            production[order.ordinal()]=Math.max(0,Math.min(order.target,tag.getInteger("made_"+order.key)));
        for (Technology tech:Technology.TREE) {
            completed[tech.ordinal()]=Math.max(0,Math.min(tech.sets,tag.getInteger(tech.id)));
            if (done(tech)) finished|=1<<tech.ordinal();
        }
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        for (FactoryOrder order:FactoryOrder.ALL) tag.setInteger("made_"+order.key,batches(order));
        for (Technology tech:Technology.TREE) tag.setInteger(tech.id,count(tech));
        return tag;
    }
}

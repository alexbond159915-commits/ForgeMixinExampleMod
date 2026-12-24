package com.example.examplemod.pcb;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.plant.Programs;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.items.ItemStackHandler;

/** The drafts belong to the bench. Etched artwork and completed joints travel with the workpiece. */
public final class TileSolderBench extends TileEntity {
    public static final int MASK=0, WORK=1, GEL=2, IRON=3, PART=4, SOLDER=5, OUT=6, RESISTOR=7, TRANSISTOR=8, SLOTS=9;
    private static final String JOINTS="SolderedPads", MOUNTED="MountedParts", DAMAGE="HeatStrikes";
    private final long[] drafts=new long[Circuit.values().length];

    final ItemStackHandler items=new ItemStackHandler(SLOTS) {
        @Override public int getSlotLimit(int slot) {
            return slot==MASK || slot==WORK || slot==IRON ? 1 : 64;
        }
        @Override protected void onContentsChanged(int slot) { markDirty(); }
    };

    static boolean accepts(int slot,ItemStack stack) {
        if (stack.isEmpty()) return false;
        switch (slot) {
            case MASK: return identify(stack,false)!=null;
            case WORK: return Programs.is(stack,"copper_clad") || identify(stack,true)!=null;
            case GEL: return Programs.is(stack,"etching_gel");
            case IRON: return stack.getItem() instanceof SolderingIron;
            case PART:
                for (Circuit c:Circuit.values()) if (Programs.is(stack,c.component)) return true;
                return false;
            case RESISTOR: return Programs.is(stack,"resistor");
            case TRANSISTOR: return Programs.is(stack,"transistor");
            case SOLDER: return Programs.is(stack,"solder");
            default: return false;
        }
    }

    public static Circuit identify(ItemStack stack,boolean etched) {
        for (Circuit c:Circuit.values()) if (Programs.is(stack,etched?c.etched:c.mask)) return c;
        return null;
    }

    public static int joints(ItemStack board,Circuit c) {
        return board.hasTagCompound() ? board.getTagCompound().getInteger(JOINTS) & c.complete : 0;
    }

    public static int mounted(ItemStack board,Circuit c) {
        // Old saves only recorded solder joints. Keep the corresponding parts installed.
        int bits=board.hasTagCompound() ? board.getTagCompound().getInteger(MOUNTED) : 0;
        return (bits | joints(board,c)) & c.complete;
    }

    public static int strikes(ItemStack board,Circuit c) {
        int n=board.hasTagCompound() ? board.getTagCompound().getInteger(DAMAGE) : 0;
        return Math.max(0,Math.min(n,c.tolerance-1));
    }

    private void play(SoundEvent event,float volume,float pitch) {
        if (world!=null) world.playSound(null,pos,event,SoundCategory.BLOCKS,volume,pitch);
    }

    private ItemStack copyWork() {
        ItemStack board=slot(WORK).copy();
        if (!board.hasTagCompound()) board.setTagCompound(new NBTTagCompound());
        return board;
    }

    boolean mount(int pad,int choice) {
        Circuit c=etched();
        if (c==null || slot(WORK).getCount()!=1) return false;
        int bits=mounted(slot(WORK),c);
        int input=choice==0 ? RESISTOR : TRANSISTOR;
        if (!c.fits(pad,choice,bits) || !accepts(input,slot(input))) return false;
        ItemStack board=copyWork();
        board.getTagCompound().setInteger(MOUNTED,bits|(1<<pad));
        items.extractItem(input,1,false);
        items.setStackInSlot(WORK,board);
        play(SoundEvents.BLOCK_LEVER_CLICK,0.22F,1.25F);
        return true;
    }

    public static ItemStack part(String name) {
        Item item=Item.getByNameOrId(ExampleMod.MODID+":"+name);
        return item==null ? ItemStack.EMPTY : new ItemStack(item);
    }

    ItemStack slot(int i) { return items.getStackInSlot(i); }
    public Circuit etched() { return identify(slot(WORK),true); }
    public Circuit layout() {
        Circuit board=etched();
        return board!=null ? board : identify(slot(MASK),false);
    }

    long drawing() {
        Circuit c=layout();
        return c==null ? 0L : drafts[c.ordinal()];
    }

    boolean edit(int action) {
        Circuit c=identify(slot(MASK),false);
        if (c==null || !Programs.is(slot(WORK),"copper_clad") || slot(WORK).getCount()!=1) return false;
        int i=c.ordinal();
        if (action==Circuit.ETCH) {
            if (drafts[i]!=c.traces || !accepts(GEL,slot(GEL))) return false;
            ItemStack etched=part(c.etched);
            if (etched.isEmpty()) return false;
            items.extractItem(GEL,1,false);
            items.setStackInSlot(WORK,etched);
            drafts[i]=0;
            play(SoundEvents.BLOCK_FIRE_EXTINGUISH,0.22F,1.65F);
        } else {
            long next=Circuit.draw(drafts[i],action);
            if (next==drafts[i]) return false;
            drafts[i]=next;
        }
        markDirty();
        return true;
    }

    public boolean ready(Circuit c) {
        if (c==null || etched()!=c || slot(WORK).getCount()!=1
                || mounted(slot(WORK),c)!=c.complete || !accepts(IRON,slot(IRON))
                || !Programs.is(slot(PART),c.component) || !accepts(SOLDER,slot(SOLDER))) return false;
        ItemStack out=slot(OUT);
        return out.isEmpty() || (Programs.is(out,c.result) && !out.hasTagCompound() && out.getCount()<out.getMaxStackSize());
    }

    boolean canHeat(Circuit c,int pad) {
        return ready(c) && pad>=0 && pad<c.contacts && (joints(slot(WORK),c) & (1<<pad))==0;
    }

    private void useIron() {
        items.extractItem(SOLDER,1,false);
        ItemStack iron=slot(IRON).copy();
        int damage=iron.getItemDamage()+1;
        if (damage>=iron.getMaxDamage()) items.setStackInSlot(IRON,ItemStack.EMPTY);
        else {
            iron.setItemDamage(damage);
            items.setStackInSlot(IRON,iron);
        }
    }

    // Only the chip breaks. A replacement needs new joints, not another etched board.
    boolean overheat(Circuit c,int pad) {
        if (!canHeat(c,pad)) return false;
        ItemStack board=copyWork();
        int n=strikes(board,c)+1;
        boolean failed=n>=c.tolerance;
        useIron();
        if (failed) {
            items.extractItem(PART,1,false);
            board.getTagCompound().setInteger(MOUNTED,c.complete);
            board.getTagCompound().removeTag(JOINTS);
            board.getTagCompound().removeTag(DAMAGE);
        } else board.getTagCompound().setInteger(DAMAGE,n);
        items.setStackInSlot(WORK,board);
        play(failed ? SoundEvents.ENTITY_ITEM_BREAK : SoundEvents.BLOCK_FIRE_EXTINGUISH,0.4F,failed ? 0.8F : 1.5F);
        return failed;
    }

    boolean solder(Circuit c,int pad,long ticks) {
        if (!canHeat(c,pad) || !c.hotEnough(pad,ticks)) return false;
        ItemStack board=copyWork();
        int progress=joints(board,c) | (1<<pad);
        boolean done=progress==c.complete;
        ItemStack result=part(c.result);
        if (done && (result.isEmpty() || !items.insertItem(OUT,result,true).isEmpty())) return false;

        useIron();
        if (done) {
            items.extractItem(PART,1,false);
            items.setStackInSlot(WORK,ItemStack.EMPTY);
            items.insertItem(OUT,result,false);
        } else {
            board.getTagCompound().setInteger(JOINTS,progress);
            items.setStackInSlot(WORK,board);
        }
        play(done ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : SoundEvents.BLOCK_LEVER_CLICK,0.35F,done ? 1.4F : 1.9F);
        return true;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Inventory",items.serializeNBT());
        for (Circuit c:Circuit.values()) tag.setLong(c.mask,drafts[c.ordinal()]);
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("Inventory")) {
            NBTTagCompound inventory=tag.getCompoundTag("Inventory").copy();
            inventory.setInteger("Size",SLOTS);
            items.deserializeNBT(inventory);
        }
        for (Circuit c:Circuit.values()) drafts[c.ordinal()]=tag.getLong(c.mask)&((1L<<Circuit.CELLS)-1);
    }
}

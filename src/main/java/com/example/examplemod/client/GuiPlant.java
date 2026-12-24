package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.plant.*;
import com.example.examplemod.client.model.MachinePorts;
import com.example.examplemod.plant.Programs.Run;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static com.example.examplemod.plant.PlantContainer.*;

@SideOnly(Side.CLIENT)
public final class GuiPlant extends GuiContainer {
    private static final int WHITE=0xEBF0E8, GREY=0xA6B6BE, BLUE=0x74D0E2, GOLD=0xF5C174;
    private final PlantContainer data;
    private final Plant kind;
    private GuiButton power, prev, next, drain, drainAux;
    private int page;
    private GuiButton pageButton;
    private boolean quarry() { return kind==Plant.QUARRY; }

    public GuiPlant(PlantContainer container) {
        super(container);
        data=container;
        kind=data.unit.kind();
        xSize=246;
        ySize=228;
    }

    private int v(int field) { return data.value(field); }
    private Run run() { return Programs.get(kind,v(INDEX)); }
    private String tr(String id) { return I18n.format("plant."+id); }
    private boolean study() { return kind==Plant.LAB_BENCH && run().tier>0; }
    private int remaining(boolean full) {
        int work=Math.max(0,v(DURATION)-(full?0:v(PROGRESS)));
        int rate=Math.max(1,v(RATE));
        return (work+rate-1)/rate;
    }

    private String clock(int ticks) {
        int seconds=(ticks+19)/20;
        return seconds/60+":"+(seconds%60<10?"0":"")+seconds%60;
    }

    private void conditions(List<String> tip) {
        Run r=run();
        if (v(READY)==0 || v(DURATION)<=1) return;
        int ticks=remaining(true);
        tip.add(I18n.format("plant.cycle",clock(ticks),ticks));
        tip.add(I18n.format("plant.remaining",clock(remaining(false))));
        if (kind.organicReactor()) {
            tip.add(I18n.format("plant.hours",r.ticks/Programs.HOUR));
            if (!r.controlled) tip.add(tr("hold"));
        }
        if (r.pressure>101 && kind.layout.pneumatic()) {
            tip.add(I18n.format("plant.airStock",v(AIR),TileRegulator.CAPACITY));
            tip.add(tr("airHint"));
        }
        if (r.controlled) {
            tip.add(I18n.format("plant.thermal",r.temperature+TilePlant.TRIP_DELTA));
            tip.add(tr("governor"));
        }
        if (r.temperature>0 || r.pressure!=101) tip.add(tr("target")+" "+(r.temperature>0?r.temperature+" K / ":"")+r.pressure+" kPa");
        if (!r.requiredModule.isEmpty()) tip.add(tr("fixed")+" "+r.requiredModule.getDisplayName());
        if (kind.organicReactor() || kind.refineryStructure()) {
            tip.add(tr("layout."+kind.id));
            if (kind==Plant.POLYCONDENSER) tip.add(tr("pumpPos"));
        }
    }

    private boolean lineClear() {
        for (int i=0;i<Programs.LINE_INPUTS;i++)
            if (inventorySlots.getSlot(Programs.inputSlot(i)).getHasStack()) return false;
        return true;
    }
    private boolean laboratory() { return kind==Plant.RESEARCH_LAB; }
    private boolean line() { return kind==Plant.ASSEMBLY_LINE; }
    private GuiButton button(int id,int x,int y,int w,String text) {
        GuiButton b=new GuiButton(id,guiLeft+x,guiTop+y,w,16,text);
        buttonList.add(b);
        return b;
    }

    @Override public void initGui() {
        super.initGui();
        buttonList.clear();
        power=button(0,181,5,57,"");
        if (laboratory()) {
            pageButton=button(90,110,5,31,"1/"+Technology.PAGES);
            return;
        }
        if (quarry()) {
            button(1,8,25,17,"<");
            button(2,221,25,17,">");
            button(3,8,44,17,"-");
            button(4,102,44,17,"+");
            button(5,124,44,43,"");
            button(6,172,44,66,tr("mine.reset"));
            return;
        }
        if (!line() && kind!=Plant.SERIES_WORKS && kind!=Plant.PUMPJACK && !kind.relay() && kind!=Plant.BATTERY_RACK && kind!=Plant.VACUUM_PUMP && kind!=Plant.HEAT_STORE)
            drain=button(3,180,132,58,tr(kind.dualFeed()?"drainA":"drain"));
        if (kind.dualFeed()) drainAux=button(4,119,132,58,tr("drainAux"));
        if (Programs.list(kind).size()>1) {
            prev=button(1,8,25,17,"<");
            next=button(2,221,25,17,">");
        }
    }
    @Override protected void actionPerformed(GuiButton b) {
        if (b==pageButton) { page=(page+1)%Technology.PAGES; return; }
        if (b.enabled) {
            int steps=(b==prev || b==next) && quickScroll() && isShiftKeyDown() ? 5 : 1;
            for (int i=0;i<steps;i++) mc.playerController.sendEnchantPacket(inventorySlots.windowId,b.id);
        }
    }

    private boolean quickScroll() {
        return !line() && kind!=Plant.LAB_BENCH && Programs.manualCount(kind)>10;
    }
    private void text(String s,int x,int y,int w,int color) {
        if (fontRenderer.getStringWidth(s)>w) s=fontRenderer.trimStringToWidth(s,w-10)+"...";
        fontRenderer.drawString(s,x,y,color);
    }
    private void bar(int x,int y,int width,int h,int value,int max,int c) {
        drawRect(x,y,x+width,y+h,0xFF0E171B);
        int fill=(int)Math.min(width-2,Math.max(0,(long)(width-2)*value/Math.max(1,max)));
        if (fill>0) drawRect(x+1,y+1,x+1+fill,y+h-1,0xFF000000|c);
    }
    private ItemStack hint(int i) {
        if (quarry()) return i==0?new ItemStack(Item.getByNameOrId(ExampleMod.MODID+":pulse_charge")):ItemStack.EMPTY;
        if (laboratory()) return new ItemStack(Item.getByNameOrId(ExampleMod.MODID+":"+Technology.PACKS[i]));
        if (v(READY)==0 || (study() && v(STATE)==TilePlant.RESEARCHED)) return ItemStack.EMPTY;
        Run r=run();
        switch (i) {
            case 0: return r.first;
            case 1: return r.second;
            case 2: return r.result;
            case 3: return r.byproduct;
            case 4: return r.requiredModule.isEmpty()?r.third:r.requiredModule;
            default: return r.ingredient(i);
        }
    }
    @Override protected void drawGuiContainerBackgroundLayer(float partialTicks,int mx,int my) {
        int x=guiLeft,y=guiTop;
        drawRect(x,y,x+xSize,y+ySize,0xFF0B0F12);
        drawRect(x+1,y+1,x+245,y+227,0xFF68777A);
        drawRect(x+3,y+3,x+243,y+225,0xFF273237);
        drawRect(x+5,y+5,x+179,y+21,0xFF141E23);
        drawRect(x+5,y+5,x+8,y+21,0xFF4AACAE);
        drawRect(x+7,y+132,x+239,y+133,0xFF647477);
        for (Slot slot:inventorySlots.inventorySlots) {
            int sx=x+slot.xPos,sy=y+slot.yPos;
            drawRect(sx-1,sy-1,sx+17,sy+17,0xFF12181B);
            drawRect(sx,sy,sx+16,sy+16,0xFF475359);
        }
        RenderHelper.enableGUIStandardItemLighting();
        for (int i=0;i<data.machineSlots;i++) {
            Slot s=inventorySlots.getSlot(i);
            ItemStack ghost=hint(i);
            if (s.getHasStack() || ghost.isEmpty()) continue;
            int sx=x+s.xPos,sy=y+s.yPos;
            itemRender.renderItemAndEffectIntoGUI(ghost,sx,sy);
            itemRender.renderItemOverlayIntoGUI(fontRenderer,ghost,sx,sy,null);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            drawRect(sx,sy,sx+16,sy+16,0x80121C22);
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.color(1F,1F,1F,1F);
    }
    private String title() {
        if (v(READY)==0) return tr("insert");
        Run r=run();
        if (study()) return v(STATE)==TilePlant.RESEARCHED ? I18n.format("plan.hint"+AssemblyPlan.MAX_TIER) : tr("mode."+r.key);
        String name=!r.result.isEmpty()?r.result.getDisplayName():kind==Plant.LAB_BENCH?
                r.second.getDisplayName():tr("mode."+r.key);
        return (v(INDEX)+1)+"/"+Programs.manualCount(kind)+"  "+name;
    }
    private FluidStack stored(int field) {
        if (v(field)==0) return null;
        for (Map.Entry<Fluid,Integer> e:FluidRegistry.getRegisteredFluidIDs().entrySet())
            if (e.getValue()+1==v(field)) return new FluidStack(e.getKey(),v(field+1));
        return null;
    }
    private String fluidName(FluidStack f) { return f==null?"-":f.getFluid().getLocalizedName(f); }
    private FluidStack expected(int i) { return i==0?run().feed:i==1?run().output:i==2?run().secondary:run().cofeed; }

    @Override protected void drawGuiContainerForegroundLayer(int x,int y) {
        text(I18n.format("tile.examplemod."+kind.id+".name"),12,9,laboratory()?94:129,WHITE);
        text(MachineLayout.rank(kind.layout.tier),142,9,17,BLUE);
        if (kind.layout.tier>1) {
            drawRect(161,5,179,21,0xFF226466);
            text("?",167,9,10,WHITE);
        }
        drawRect(8,134,37,147,0xFF123C43);
        text("I/O",13,136,23,BLUE);
        text(I18n.format("container.inventory"),43,136,kind.dualFeed()?74:132,GREY);
        if (laboratory()) {
            drawStudies();
            return;
        }
        if (quarry()) {
            int area=Math.max(1,v(AREA)), speed=v(SPEED);
            int total=Quarry.total(data.unit.getPos(),area);
            String ore=v(ORE)==0?tr("mine.all"):new ItemStack(Quarry.ore(v(ORE))).getDisplayName();
            text(ore,31,29,185,WHITE);
            text(tr("mine.area")+" "+area,30,48,70,BLUE);
            text(v(ENERGY)+" FE",10,65,112,GOLD);
            text("-"+Quarry.cost(area,speed)+" FE/t",128,65,108,GOLD);
            bar(9,76,228,5,v(CURSOR),total,BLUE);
            text(v(STATE)==TilePlant.POWER?tr("mine.wait")+" "+Quarry.cost(area,speed)*20+" FE":
                    tr("state."+v(STATE)),10,85,224,v(STATE)==TilePlant.RUN?BLUE:GOLD);
            text(tr("mine.count")+" "+v(MINED)+"   "+tr("mine.skip")+" "+v(SKIPPED),10,98,227,WHITE);
            return;
        }
        text(title(),30,29,186,v(BLOCKED)!=0?GOLD:WHITE);
        if (line()) {
            bar(133,55,34,9,v(PROGRESS),v(DURATION),BLUE);
            text(tr("card"),217,43,23,GREY);
            text(v(READY)==0?"-":v(COST)+" FE/t",134,73,71,GREY);
            text(v(ENERGY)+" FE",11,87,67,GOLD);
            bar(81,88,46,6,v(ENERGY),data.unit.capacity(),GOLD);
            text(tr("lineSlots"),134,87,104,GREY);
            text(tr("structure"),10,101,227,BLUE);
        } else {
            bar(82,51,51,7,v(PROGRESS),v(DURATION),BLUE);
            text(v(READY)==0?"-":run().generation>0?"+"+v(PRODUCTION)+" FE":v(COST)*Math.max(1,v(RATE))+" FE/t",81,60,55,GREY);
            text(tr(study()?"card":"book"),184,52,29,GREY);
            text(v(ENERGY)+" FE",11,73,71,GOLD);
            bar(10,83,70,5,v(ENERGY),data.unit.capacity(),GOLD);
            FactoryOrder order=run().order;
            if (order!=null) {
                text(I18n.format("plant.works.lots",lots(order),order.target),84,73,104,BLUE);
                bar(84,83,98,5,lots(order),order.target,BLUE);
            } else {
                text(v(TEMP)+" K",84,73,46,WHITE);
                text(v(PRESSURE)+" kPa",133,73,58,WHITE);
            }
            text(tr("wear")+" "+v(WEAR)/80+"%",190,73,49,GREY);
            if (order!=null) {
                for (int i=0;i<2;i++) {
                    int length=v(ROUTES+i);
                    String from=sourceLabel(order,i);
                    String distance=order.source(i)==null?"":length==0?"  ≥ "+FactoryOrder.DISTANCE+" m":"  "+length+" m";
                    text(from+distance,11,91+11*i,225,length>0?0x8DE4A8:order.source(i)==null?GREY:GOLD);
                }
            } else if (kind==Plant.SERIES_WORKS) {
                text(tr("works.localRun"),11,96,226,GREY);
            } else if (study()) {
                boolean needsFluid=run().feed!=null;
                text(v(STATE)==TilePlant.RESEARCHED ? tr("studyHint") : needsFluid ? tr("sample"+run().tier)
                        : I18n.format("plan.study"+(run().tier-1)),11,needsFluid?91:97,225,BLUE);
                if (needsFluid) text(v(FEED+1)+" / "+run().feed.amount+" mB   "+fluidName(run().feed),11,102,225,GREY);
            } else if (kind==Plant.PUMPJACK) {
                text(I18n.format("plant.stock",v(RESERVE)),11,91,225,BLUE);
                text(I18n.format("plant.delivery",v(PRODUCT+1)),11,102,225,GREY);
            } else if (kind.relay() || kind==Plant.BATTERY_RACK || kind==Plant.HEAT_STORE || kind==Plant.VACUUM_PUMP) {
                text(tr("flow")+" "+v(LOAD)+" FE/t  "+(kind==Plant.TRANSFORMER?240:48)+" V",11,97,225,BLUE);
            } else {
                int step=kind.dualFeed()?57:77;
                for (int i=0;i<(kind.dualFeed()?4:3);i++) {
                    int field=i==3?COFEED:FEED+2*i,xx=10+step*i;
                    FluidStack f=stored(field);
                    String inlet=kind.dualFeed()?(i==0?"A ":i==3?"B ":""):"";
                    text(inlet+fluidName(f==null?expected(i):f),xx,92,step-5,f==null?GREY:BLUE);
                    bar(xx,102,step-5,5,v(field+1),TilePlant.CAPACITY,BLUE);
                }
            }
        }
        boolean firstDone=study() && run().tier==2 && v(STATE)==TilePlant.STUDY;
        boolean timed=v(READY)==1 && v(DURATION)>1 && v(STATE)!=TilePlant.RESEARCHED;
        boolean hot=run().controlled && v(STATE)==TilePlant.RUN && v(TEMP)>=run().temperature+8;
        text(hot?tr("hot"):firstDone?tr("studyReady"):tr("state."+v(STATE)),10,115,timed?181:227,
                hot?0xff9065:v(STATE)==TilePlant.RUN || firstDone ? 0x8DE4A8 : GOLD);
        if (timed) text(clock(remaining(false)),199,115,39,v(STATE)==TilePlant.RUN?BLUE:GREY);
        if (v(BLOCKED)!=0 && run().requires!=null) {
            drawRect(8,111,238,129,0xFF332B20);
            text(tr("study.lock")+" "+studyName(run().requires),11,115,225,GOLD);
        }
    }

    private String studyName(Technology t) { return tr("tech."+t.id); }
    private boolean shown(Technology t) {
        if (page>=2) return t.column>=4*page && t.column<4*page+4;
        return page==0 ? t.column<=4 : t.column>=4 && t.column<8;
    }
    private int studyX(Technology t) { return 9+(page==0?47*t.column:62*(t.column-4*page)); }
    private int studyY(Technology t) { return 26+13*t.row; }
    private int count(Technology t) { return v(STUDIES+t.ordinal()); }

    private int lots(FactoryOrder order) { return order==null?0:v(ORDERS+order.ordinal()); }

    private boolean eligible(Technology t,int mask) {
        return t.eligible(mask,count(t),lots(t.order()));
    }

    private String sourceLabel(FactoryOrder order,int lane) {
        Plant from=order.source(lane);
        return (lane==0?"A  ":"B  ")+(from==null?tr("works.local"):tr("works.from")+" "+
                I18n.format("tile.examplemod."+from.id+".name"));
    }

    private void orderTip(FactoryOrder order,List<String> tip) {
        Run r=order.recipe();
        tip.add(I18n.format("plant.works.lots",lots(order),order.target)+" / "+r.result.getDisplayName());
        for (int i=0;i<2;i++) {
            ItemStack input=r.ingredient(i);
            tip.add(sourceLabel(order,i));
            tip.add("  "+input.getCount()+" x "+input.getDisplayName());
        }
        tip.add(I18n.format("plant.works.route",FactoryOrder.DISTANCE));
        if (order.source(1)!=null) tip.add(tr("works.apart"));
        tip.add(tr("works.link"));
    }

    private int completedMask() {
        int mask=0;
        for (Technology tech:Technology.TREE) if (count(tech)>=tech.sets) mask|=1<<tech.ordinal();
        return mask;
    }

    private Technology hovered(int x,int y) {
        for (Technology t:Technology.TREE)
            if (shown(t) && isPointInRegion(studyX(t),studyY(t),40,t.order()==null?20:38,x,y)) return t;
        return null;
    }

    @Override protected void mouseClicked(int x,int y,int button) throws java.io.IOException {
        if (laboratory() && button==0) {
            Technology t=hovered(x,y);
            if (t!=null) {
                if (count(t)<t.sets && eligible(t,completedMask()))
                    mc.playerController.sendEnchantPacket(inventorySlots.windowId,SELECT_STUDY+t.ordinal());
                return;
            }
        }
        super.mouseClicked(x,y,button);
    }

    private static final int[] PACK_COLOR={0xED6E5B,0x70DFA3,0x69B6F4,0xF5C174};
    private void drawStudies() {
        int finished=completedMask();
        Technology selected=Technology.TREE[v(INDEX)];
        for (Technology t:Technology.TREE) for (Technology parent:t.parents) {
            if (!shown(t) || !shown(parent)) continue;
            int y=studyY(t)+10,py=studyY(parent)+10,left=studyX(parent)+40;
            int color=eligible(t,finished)?0xFF68C6B9:0xFF596669;
            if (t.column==parent.column) {
                drawRect(left-21,py+10,left-19,y-10,color);
                continue;
            }
            drawRect(left,py,left+4,py+1,color);
            drawRect(left+3,Math.min(y,py),left+4,Math.max(y,py)+1,color);
            drawRect(left+3,y,studyX(t),y+1,color);
        }
        for (Technology t:Technology.TREE) {
            if (!shown(t)) continue;
            int x=studyX(t),y=studyY(t);
            boolean done=count(t)>=t.sets,open=eligible(t,finished);
            int edge=selected==t?GOLD:done?0x63D599:open?BLUE:0x54636A;
            drawRect(x,y,x+40,y+20,0xFF000000|edge);
            drawRect(x+1,y+1,x+39,y+19,done?0xFF1E4839:open?0xFF173944:0xFF182226);
            String name=tr("node."+t.id);
            text(name,x+Math.max(2,(40-fontRenderer.getStringWidth(name))/2),y+4,36,done?0x8DE4A8:open?WHITE:GREY);
            for (int i=0;i<t.packs;i++) drawRect(x+3+9*i,y+14,x+10+9*i,y+17,0xFF000000|PACK_COLOR[i]);
        }
        if (page==4) {
            for (Technology t:Technology.TREE) if (t.order()!=null) {
                FactoryOrder order=t.order();
                int x=studyX(t), n=lots(order);
                bar(x,48,40,4,n,order.target,BLUE);
                text(n+"/"+order.target,x+11,54,34,n==order.target?0x8DE4A8:GOLD);
            }
            text(tr("works.caption"),10,66,225,GREY);
        }
        text(studyName(selected),10,78,180,WHITE);
        text(count(selected)+" / "+selected.sets,194,78,44,GOLD);
        for (int i=0;i<4;i++) drawRect(11+23*i,90,29+23*i,92,
                i<selected.packs?0xFF000000|PACK_COLOR[i]:0xFF485356);
        text(v(ENERGY)+" FE",109,93,64,GOLD);
        text(selected.fe+" FE/t",179,93,58,GREY);
        int work=Math.min(selected.sets*selected.ticks,count(selected)*selected.ticks+v(PROGRESS));
        bar(109,104,128,7,work,selected.sets*selected.ticks,BLUE);
        text(tr("state."+v(STATE)),10,118,184,v(STATE)==TilePlant.RUN?BLUE:GOLD);
        text(clock(selected.sets*selected.ticks-work),199,118,39,WHITE);
    }

    private void studyTooltip(Technology t,List<String> tip) {
        tip.add(studyName(t)+"  "+count(t)+"/"+t.sets);
        if (count(t)>=t.sets) tip.add("\u00a7a"+tr("state."+TilePlant.DISCOVERED));
        else if (eligible(t,completedMask())) tip.add(tr("study.select"));
        for (Technology parent:t.parents) if (count(parent)<parent.sets)
            tip.add("\u00a76"+tr("study.first")+" "+studyName(parent));
        Technology extra=t.industryParent();
        if (extra!=null && count(t)==0 && count(extra)<extra.sets)
            tip.add("\u00a76"+tr("study.first")+" "+studyName(extra)+" (5/5)");
        if (t.order()!=null) orderTip(t.order(),tip);
        tip.add(I18n.format("plant.study.cost",t.fe,clock(t.ticks)));
        for (int i=0;i<t.packs;i++) tip.add((t.sets-count(t))+" x "+hint(i).getDisplayName());
        tip.add("\u00a7b"+tr("study.opens"));
        for (Plant machine:Plant.values()) for (Run r:Programs.list(machine)) if (r.requires==t) {
            String result=!r.result.isEmpty()?r.result.getDisplayName():fluidName(r.output);
            tip.add(I18n.format("tile.examplemod."+machine.id+".name")+" / "+result);
        }
    }

    private void ports(List<String> tip) {
        MachinePorts ports=MachinePorts.of(kind);
        tip.add(tr("io.title"));
        if (ports.feed) tip.add("\u00a7b"+tr(ports.alternate?"io.both":"io.a"));
        if (ports.second) tip.add("\u00a79"+tr("io.b"));
        if (ports.water) tip.add("\u00a7b"+tr("io.water"));
        if (kind.layout.pneumatic()) tip.add("\u00a7d"+tr("io.air"));
        if (ports.bottom) tip.add("\u00a76"+tr(kind==Plant.PUMPJACK?"io.oil":"io.out"));
        if (ports.residue) tip.add("\u00a76"+tr("io.side"));
        if (!kind.passive()) {
            String id=kind.generator()?"send":kind.relay()?"relay":kind==Plant.BATTERY_RACK?"storage":"power";
            tip.add("\u00a7e"+tr("io."+id));
        }
        if (kind==Plant.SERIES_WORKS && run().order!=null) {
            tip.add(tr("works.link"));
            tip.add(I18n.format("plant.works.route",FactoryOrder.DISTANCE));
        }
        if (ports.itemsIn || ports.itemsOut) {
            String id=!ports.itemsIn?"take":!ports.itemsOut?"give":"items";
            tip.add("\u00a7a"+tr("io."+id));
        }
        if (kind==Plant.POLYCONDENSER) tip.add(tr("io.pump"));
        if (tip.size()==1) tip.add(tr("io.none"));
    }

    // A read-only hover panel uses the same relative coordinates as the server checks.
    private void drawPlan() {
        MachineLayout layout=kind==Plant.ASSEMBLY_LINE && data.unit.assemblyStructure()==AssemblyStructure.COMPACT
                ? MachineLayout.COMPACT_LINE:kind.layout;
        World world=data.unit.getWorld();
        BlockPos core=data.unit.getPos();
        GlStateManager.pushMatrix();
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        try {
            GlStateManager.translate(guiLeft,guiTop,300);
            drawRect(4,23,242,225,0xFF132126);
            text(I18n.format("plant.build",MachineLayout.rank(layout.tier),layout.width,layout.depth,layout.height),10,29,226,BLUE);
            text(tr("view"),10,42,226,WHITE);
            int size=Math.min(16,(224/layout.height-4)/layout.width);
            int span=layout.width*size+4;
            int left=(xSize-layout.height*span)/2;
            for (int h=0;h<layout.height;h++) {
                int start=left+h*span;
                text(""+(h+1),start+span/2-4,54,14,GOLD);
                for (int i=0;i<layout.width;i++) for (int j=0;j<layout.depth;j++) {
                    int x=start+i*size,y=65+j*size;
                    drawRect(x,y,x+size-1,y+size-1,0xFF25363A);
                }
            }
            StringBuilder legend=new StringBuilder();
            for (MachineLayout.Cell cell:layout.cells) {
                char c=cell.symbol;
                int x=left+cell.y*span+(cell.x+layout.centre)*size,y=65+(layout.depth-1-cell.z)*size;
                BlockPos at=cell.at(core,data.unit.facing());
                boolean ok=MachineLayout.matches(world,at,c);
                int color=ok?(c=='C'?0xFF137C8C:0xFF266449):0xFF953D32;
                if (!ok && c=='W' && world.isBlockLoaded(at) && world.getBlockState(at).getBlock()==Geology.joint)
                    color=0xFFB27120;
                drawRect(x,y,x+size-1,y+size-1,color);
                text(""+c,x+(size-6)/2,y+(size-8)/2,9,WHITE);
                if (c!='C' && legend.indexOf(""+c)<0) legend.append(c);
            }
            int top=69+layout.depth*size;
            for (int i=0;i<legend.length();i++) {
                char c=legend.charAt(i);
                text(c+" "+layout.count(c)+" "+tr("part."+c),10+114*(i%2),top+11*(i/2),112,WHITE);
            }
            text(tr("planKey"),10,190,228,BLUE);
            text(tr("planColors"),10,202,228,GOLD);
            if (layout.tier>=4) text(tr("weldHelp"),10,214,228,WHITE);
        } finally {
            GlStateManager.enableDepth();
            GlStateManager.popMatrix();
        }
    }

    @Override public void drawScreen(int x,int y,float p) {
        if (laboratory()) pageButton.displayString=(page+1)+"/"+Technology.PAGES;
        if (quarry()) for (GuiButton b:buttonList) {
            b.enabled=b.id==0 || b.id==5 || v(ENABLED)==0;
            if (b.id==5) b.displayString="x"+(1<<v(SPEED));
        }
        if (drain!=null) drain.enabled=v(FEED+1)>0;
        if (drainAux!=null) drainAux.enabled=v(AUX)>0;
        power.displayString=v(STATE)==TilePlant.TRIPPED?tr("reset"):I18n.format("gui.examplemod."+(v(ENABLED)==1?"stop":"start"));
        if (prev!=null) prev.enabled=next.enabled=!study() && v(READY)==1 && !inventorySlots.getSlot(1).getHasStack()
                && (kind==Plant.LAB_BENCH || !inventorySlots.getSlot(0).getHasStack())
                && (!line() || lineClear())
                && (!kind.dualFeed() || (v(FEED+1)==0 && v(AUX)==0));
        drawDefaultBackground();
        super.drawScreen(x,y,p);
        if (kind.layout.tier>1 && isPointInRegion(161,5,18,16,x,y)) {
            drawPlan();
            return;
        }
        List<String> tip=new ArrayList<>();
        if (isPointInRegion(8,134,29,13,x,y)) {
            ports(tip);
            drawHoveringText(tip,x,y);
            return;
        }
        renderHoveredToolTip(x,y);
        if (quarry()) {
            if (isPointInRegion(8,24,230,58,x,y)) {
                tip.add(tr("mine.help"));
                tip.add(tr("mine.order"));
                BlockPos core=data.unit.getPos();
                int total=Quarry.total(core,Math.max(1,v(AREA)));
                if (v(CURSOR)<total) {
                    BlockPos target=Quarry.target(core,v(CURSOR));
                    tip.add(tr("mine.next")+" "+target.getX()+" / "+target.getY()+" / "+target.getZ());
                }
                tip.add(v(CURSOR)+" / "+total+"   "+v(ENERGY)+" / "+Quarry.BUFFER+" FE");
            } else if ((isPointInRegion(8,109,23,20,x,y) && !inventorySlots.getSlot(0).getHasStack())
                    || isPointInRegion(8,84,230,23,x,y)) {
                tip.add(tr("mine.boost")+" "+v(PULSE));
                tip.add(tr("mine.out"));
            }
            if (!tip.isEmpty()) drawHoveringText(tip,x,y);
            return;
        }
        if (laboratory()) {
            Technology t=hovered(x,y);
            if (t!=null) studyTooltip(t,tip);
            else if (isPointInRegion(8,76,230,13,x,y) || isPointInRegion(107,90,131,39,x,y))
                studyTooltip(Technology.TREE[v(INDEX)],tip);
            else for (int i=0;i<4;i++) {
                Slot slot=inventorySlots.getSlot(i);
                if (!slot.getHasStack() && isPointInRegion(slot.xPos,slot.yPos,16,16,x,y)) {
                    tip.add(hint(i).getDisplayName());
                    tip.add(tr("study.pack"+i));
                }
            }
            if (!tip.isEmpty()) drawHoveringText(tip,x,y);
            return;
        }
        if (run().order!=null && isPointInRegion(9,88,228,24,x,y)) {
            orderTip(run().order,tip);
            drawHoveringText(tip,x,y);
            return;
        }
        if (v(BLOCKED)!=0 && run().requires!=null &&
                (isPointInRegion(28,24,190,17,x,y) || isPointInRegion(9,112,230,17,x,y))) {
            tip.add(tr("study.lock")+" "+studyName(run().requires));
            tip.add(tr("study.hint"));
            drawHoveringText(tip,x,y);
            return;
        }
        for (int i=0;i<data.machineSlots;i++) {
            Slot s=inventorySlots.getSlot(i);
            if (s.getHasStack() || !isPointInRegion(s.xPos,s.yPos,16,16,x,y)) continue;
            ItemStack ghost=hint(i);
            if (!ghost.isEmpty()) {
                tip.add(ghost.getCount()+" x "+ghost.getDisplayName());
                if (run().order!=null && i<2) tip.add(sourceLabel(run().order,i));
                if (i==4 && !run().requiredModule.isEmpty()) {
                    if (Programs.is(ghost,"acid_beads")) tip.add(I18n.format("chem.tip.acid_beads"));
                    if (Programs.is(ghost,"oxide_bed")) tip.add(I18n.format("chem.tip.oxide_bed"));
                    if (Programs.is(ghost,"reforming_core")) tip.add(I18n.format("chem.tip.reforming_core"));
                    if (Programs.is(ghost,"coupling_core")) tip.add(I18n.format("chem.tip.coupling_core"));
                }
            }
            else if (i==5) {
                tip.add(tr(line()?"planTip":"logTip"));
                if (line()) tip.add(tr("planTip2"));
                if (kind==Plant.LAB_BENCH) tip.add(tr("labTip"));
            } else if (i==4 && !line()) tip.add(tr("upgrade"));
        }
        if (isPointInRegion(10,90,231,20,x,y) && (study()?run().feed!=null:drain!=null)) {
            int i=study()?0:kind.dualFeed()?Math.min(3,(x-guiLeft-10)/57):Math.min(2,(x-guiLeft-10)/77);
            int field=i==3?COFEED:FEED+2*i;
            if (study()) tip.add(I18n.format("plan.study"+(run().tier-1)));
            tip.add(tr("port"+i)+"  "+v(field+1)+"/8000 mB");
            FluidStack f=expected(i);
            if (f!=null) tip.add(fluidName(f)+"  "+f.amount+" mB");
            if (v(field)!=0) tip.add(tr("stored")+" "+fluidName(stored(field)));
            if (kind.dualFeed()) tip.add(tr("reactorPorts"));
            if (i==0) {
                if (kind==Plant.CHEMICAL_MIXER || kind==Plant.HEAT_EXCHANGER)
                    tip.add(tr("aux")+" "+v(AUX)+" mB");
                FluidStack current=stored(FEED);
                if (current!=null) {
                    Fluid type=current.getFluid();
                    tip.add(v(INLET_K)+" K / "+type.getDensity()+" kg/m3");
                    tip.add(type.isGaseous()?tr("gas"):tr("liquid"));
                    tip.add("Cp ~ "+PlantPhysics.coolant(current)+" J/kg K");
                    tip.add(type.getViscosity()+" uPa s");
                }
                for (int q=0;q<Blend.SPECIES.length;q++) if (v(MIX+q)>0)
                    tip.add(Blend.SPECIES[q]+" "+v(MIX+q)+" mmol/L");
            }
        }
        if (line() && isPointInRegion(9,98,228,13,x,y)) {
            tip.add(tr("structure"));
            tip.add(tr("corner"));
            tip.add(tr("posts"));
            tip.add(tr("clearance"));
        }
        if ((line()?isPointInRegion(131,48,38,21,x,y):isPointInRegion(80,46,54,24,x,y)) || isPointInRegion(9,112,230,17,x,y)) {
            tip.add(tr("state."+v(STATE)));
            conditions(tip);
        }
        if (!line() && isPointInRegion(80,71,156,15,x,y)) {
            if (kind.organicReactor() || kind.layout.pneumatic() || kind==Plant.SERIES_WORKS) conditions(tip);
            else tip.add(tr("target")+" "+run().temperature+" K / "+run().pressure+" kPa");
            if (kind.stages>0) tip.add(tr("stages")+" "+kind.stages);
            tip.add(tr("service"));
        }
        if (prev!=null && prev.enabled && quickScroll() && (prev.isMouseOver() || next.isMouseOver())) tip.add(tr("skipModes"));
        if (prev!=null && !study() && !prev.enabled && (prev.isMouseOver() || next.isMouseOver())) tip.add(tr(kind.dualFeed()?"clearFeeds":"clear"));
        if (drain!=null && drain.isMouseOver()) tip.add(tr("unload"));
        if (drainAux!=null && drainAux.isMouseOver()) tip.add(tr("unloadAux"));
        if (!tip.isEmpty()) drawHoveringText(tip,x,y);
    }
}

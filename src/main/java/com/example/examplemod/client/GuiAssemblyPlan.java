package com.example.examplemod.client;

import com.example.examplemod.plant.AssemblyPlan;
import com.example.examplemod.plant.PlanContainer;
import com.example.examplemod.plant.Plant;
import com.example.examplemod.plant.Programs;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class GuiAssemblyPlan extends GuiContainer {
    private static final int ROWS=6, TOP=34, STEP=25;
    private static final int WHITE=0xEBF0E8, GREY=0xA6B6BE, GREEN=0x8DE4A8, GOLD=0xF5C174;
    private final PlanContainer data;
    private final List<Programs.Run> recipes=Programs.list(Plant.ASSEMBLY_LINE);
    private final int pages=(recipes.size()+ROWS-1)/ROWS;
    private int page, hover=-1;
    private GuiButton prev,next,guide;
    private boolean reading;
    private int chapter;

    private int pageIndex() { return reading ? chapter : page; }
    // Place construction notes before the first recipes that need them.
    private static final String[] CHAPTERS={"air","guide3","guide4","welding","guide5","guide6",
            "organics","guide7","products","guide8","guide9","guide10","transport","mining"};
    private static final int[] START={0,0,0,2,3,5,6,9,10,11,11};
    private int pageCount() { return reading ? CHAPTERS.length : pages; }

    public GuiAssemblyPlan(PlanContainer data) {
        super(data);
        this.data=data;
        xSize=284;
        ySize=222;
    }

    private String tr(String key,Object... values) { return I18n.format("plan."+key,values); }
    @Override public void initGui() {
        super.initGui();
        buttonList.clear();
        buttonList.add(guide=new GuiButton(3,guiLeft+110,guiTop+197,86,17,""));
        buttonList.add(prev=new GuiButton(0,guiLeft+8,guiTop+197,23,17,"<"));
        buttonList.add(next=new GuiButton(1,guiLeft+83,guiTop+197,23,17,">"));
        buttonList.add(new GuiButton(2,guiLeft+200,guiTop+197,76,17,I18n.format("gui.done")));
    }

    @Override protected void actionPerformed(GuiButton b) {
        if (b.id==2) mc.player.closeScreen();
        else if (b.id==3) {
            reading=!reading;
            if (reading) chapter=START[Math.min(data.tier(),START.length-1)];
        } else if (reading) chapter=Math.max(0,Math.min(pageCount()-1,chapter+(b.id==0?-1:1)));
        else page=Math.max(0,Math.min(pages-1,page+(b.id==0?-1:1)));
    }

    private int rowAt(int x,int y) {
        if (reading) return -1;
        int dy=y-guiTop-TOP;
        if (x<guiLeft+8 || x>=guiLeft+276 || dy<0 || dy>=ROWS*STEP || dy%STEP>=23) return -1;
        int i=page*ROWS+dy/STEP;
        return i<recipes.size()?i:-1;
    }

    @Override protected void mouseClicked(int x,int y,int button) throws IOException {
        int i=rowAt(x,y);
        if (i>=0) {
            if (button==0 && recipes.get(i).tier<=data.tier())
                mc.playerController.sendEnchantPacket(inventorySlots.windowId,i);
            return;
        }
        super.mouseClicked(x,y,button);
    }

    private void icon(ItemStack stack,int x,int y) {
        if (stack.isEmpty()) return;
        itemRender.renderItemAndEffectIntoGUI(stack,x,y);
        itemRender.renderItemOverlayIntoGUI(fontRenderer,stack,x,y,null);
    }

    @Override protected void drawGuiContainerBackgroundLayer(float partial,int mx,int my) {
        int x=guiLeft,y=guiTop;
        drawRect(x,y,x+xSize,y+ySize,0xFF0B0F12);
        drawRect(x+1,y+1,x+283,y+221,0xFF68777A);
        drawRect(x+3,y+3,x+281,y+219,0xFF273237);
        drawRect(x+7,y+6,x+277,y+21,0xFF141E23);
        drawRect(x+7,y+6,x+10,y+21,0xFF4AACAE);
        if (reading) {
            for (int n=0;n<3;n++) {
                int top=y+TOP+50*n;
                drawRect(x+8,top,x+276,top+47,0xFF162329);
                drawRect(x+8,top,x+11,top+47,0xFF4AACAE);
            }
            return;
        }
        for (int k=0;k<ROWS;k++) {
            int i=page*ROWS+k,v=y+TOP+k*STEP;
            if (i>=recipes.size()) break;
            Programs.Run r=recipes.get(i);
            boolean locked=r.tier>data.tier();
            drawRect(x+8,v,x+276,v+23,i==hover?0xFF45585D:data.selected(i)?0xFF20423C:0xFF162329);
            drawRect(x+8,v,x+11,v+23,locked?0xFFE2A452:data.selected(i)?0xFF65CB9C:0xFF52676D);
            RenderHelper.enableGUIStandardItemLighting();
            icon(r.result,x+33,v+3);
            icon(r.first,x+207,v+3);
            icon(r.second,x+230,v+3);
            icon(r.third,x+253,v+3);
            RenderHelper.disableStandardItemLighting();
        }
        GlStateManager.color(1,1,1,1);
    }

    private void label(String s,int x,int y,int width,int color) {
        if (fontRenderer.getStringWidth(s)>width) s=fontRenderer.trimStringToWidth(s,width-10)+"...";
        fontRenderer.drawString(s,x,y,color);
    }

    @Override protected void drawGuiContainerForegroundLayer(int x,int y) {
        label((pageIndex()+1)+" / "+pageCount(),42,202,39,WHITE);
        if (reading) {
            String key=CHAPTERS[chapter];
            int level=key.startsWith("guide")?Integer.parseInt(key.substring(5)):0;
            label(tr(level>0?"chapter"+level:key),15,10,256,WHITE);
            label(tr("tier",data.tier()),12,24,252,GOLD);
            for (int n=0;n<9;n++) {
                int top=TOP+50*(n/3)+5+13*(n%3);
                label(tr(key+"."+n),15,top,257,n%3==0?GREEN:WHITE);
            }
            label(tr(level>0?"study"+(level-1):"products".equals(key)?"reward":key+".tip"),10,185,265,GOLD);
            return;
        }
        label(tr("title"),15,10,162,WHITE);
        label(tr("count",data.count(),recipes.size()),179,10,95,GREEN);
        label(tr("tier",data.tier()),12,24,189,GOLD);
        label(tr("parts"),207,24,67,GREY);
        for (int k=0;k<ROWS;k++) {
            int i=page*ROWS+k;
            if (i>=recipes.size()) break;
            Programs.Run r=recipes.get(i);
            int v=TOP+k*STEP+8;
            boolean locked=r.tier>data.tier();
            label(locked?"L"+r.tier:data.selected(i)?"[+]":"[ ]",13,v,20,locked?GOLD:data.selected(i)?GREEN:GREY);
            label(r.result.getDisplayName(),55,v,r.extraCount()>0?125:146,locked?GREY:WHITE);
            if (r.extraCount()>0) label("+"+r.extraCount(),183,v,22,GOLD);
        }
        label(tr("hint"+data.tier()),10,185,265,GOLD);
    }

    @Override public void drawScreen(int x,int y,float partial) {
        guide.displayString=tr(reading?"catalog":"chemistry");
        prev.enabled=pageIndex()>0;
        next.enabled=pageIndex()+1<pageCount();
        hover=rowAt(x,y);
        drawDefaultBackground();
        super.drawScreen(x,y,partial);
        if (hover<0) return;
        Programs.Run r=recipes.get(hover);
        List<String> tip=new ArrayList<>();
        tip.add(r.result.getCount()+" x "+r.result.getDisplayName());
        for (int i=0;i<3+r.extraCount();i++) {
            ItemStack s=r.ingredient(Programs.inputSlot(i));
            if (!s.isEmpty()) tip.add("  "+s.getCount()+" x "+s.getDisplayName());
        }
        if (r.reusableStencil) tip.add(I18n.format("pcb.keep"));
        tip.add(tr("cost",r.ticks,r.cost,r.ticks*r.cost));
        if (r.requires!=null) tip.add(I18n.format("plant.mine.topic")+" "+I18n.format("plant.tech."+r.requires.id));
        if (r.tier>data.tier()) {
            tip.add(tr("locked",r.tier));
            tip.add(tr("lab"));
            tip.add(tr("study"+data.tier()));
        } else tip.add(tr(data.selected(hover)?"remove":"add"));
        drawHoveringText(tip,x,y);
    }
}

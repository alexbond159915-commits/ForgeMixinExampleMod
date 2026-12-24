package com.example.examplemod.client;

import com.example.examplemod.health.CareContainer;
import com.example.examplemod.health.Condition;
import com.example.examplemod.plant.Programs;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.example.examplemod.health.CareContainer.*;
import static com.example.examplemod.health.Condition.*;

public final class GuiCare extends GuiContainer {
    private static final int PAPER=0xe2edef, FAINT=0x9cadb2, OK=0x6dd6b9, WARN=0xffc465, BAD=0xf68574;
    private static final int[] METERS={LOSS,TOXIN,INFECTION,LOAD};
    private final CareContainer data;
    private int selected;
    private boolean focused;

    public GuiCare(CareContainer data) {
        super(data);
        this.data=data;
        xSize=308;
        ySize=224;
    }

    private String tr(String key,Object... values) { return I18n.format("care."+key,values); }
    private int top(int site) { return 36+14*site+(site>=LUNGS?14:0); }
    private int siteAt(int x,int y) {
        for (int i=0;i<SITES;i++) if (isPointInRegion(8,top(i),151,13,x,y)) return i;
        return -1;
    }
    private int actionAt(int x,int y) {
        for (int i=0;i<SUPPLIES.length;i++) if (isPointInRegion(164,93+19*i,136,18,x,y)) return i;
        return -1;
    }
    private boolean ready(int i) {
        return !mc.player.isCreative() && data.get(STOCK+i)>0 &&
                Condition.allowed(selected,data.get(selected),data.get(FLAGS+selected),i,data.get(COOLDOWN));
    }

    @Override protected void mouseClicked(int x,int y,int button) throws IOException {
        int site=siteAt(x,y),action=actionAt(x,y);
        if (button==0 && site>=0) { selected=site; focused=true; }
        else if (button==0 && action>=0 && ready(action))
            mc.playerController.sendEnchantPacket(inventorySlots.windowId,selected*SUPPLIES.length+action);
        else super.mouseClicked(x,y,button);
    }

    @Override protected void drawGuiContainerBackgroundLayer(float f,int x,int y) {
        int l=guiLeft,t=guiTop;
        drawRect(l,t,l+xSize,t+ySize,0xff0d151a);
        drawRect(l+1,t+1,l+xSize-1,t+ySize-1,0xff66757a);
        drawRect(l+3,t+3,l+xSize-3,t+ySize-3,0xff233036);
        drawRect(l+7,t+6,l+301,t+21,0xff101b20);
        drawRect(l+11,t+12,l+20,t+15,0xff70d6b7);
        drawRect(l+14,t+9,l+17,t+18,0xff70d6b7);
    }

    private void label(String s,int x,int y,int width,int color) {
        fontRenderer.drawString(fontRenderer.trimStringToWidth(s,width),x,y,color);
    }

    private void meter(int value,int x,int y,int w) {
        int color=value>=50?BAD:value>0?WARN:OK;
        drawRect(x,y+3,x+w,y+7,0xff081215);
        if (value>0) drawRect(x,y+3,x+Math.max(1,w*value/100),y+7,0xff000000|color);
        String s=String.valueOf(value);
        label(s,x+w+23-fontRenderer.getStringWidth(s),y,20,color);
    }

    @Override protected void drawGuiContainerForegroundLayer(int x,int y) {
        label(tr("title"),26,10,162,PAPER);
        String state=data.get(LOAD)>=OVERDOSE?tr("danger"):data.get(BOOST)>0?tr("active",data.get(BOOST)):tr("live");
        label(state,192,10,106,data.get(LOAD)>=OVERDOSE?BAD:OK);
        label(tr("zones"),10,25,142,FAINT);
        label(tr("organs"),10,137,142,FAINT);
        for (int i=0;i<SITES;i++) {
            int row=top(i),flags=data.get(FLAGS+i);
            drawRect(8,row,159,row+13,i==selected?0xff285356:siteAt(x,y)==i?0xff35484c:0xff162329);
            if (i==selected) drawRect(8,row,10,row+13,0xff6dd6b9);
            label(tr("site."+i),13,row+3,75,i==selected?OK:PAPER);
            if (flags!=0) label("!",88,row+3,7,(flags&(BLEED|INFECTED))!=0?BAD:WARN);
            meter(data.get(i),96,row+3,36);
        }
        for (int i=0;i<METERS.length;i++) {
            label(tr("meter."+i),165,26+13*i,72,PAPER);
            meter(data.get(METERS[i]),238,26+13*i,38);
        }
        label(tr("site."+selected),165,81,76,OK);
        label(tr("stock"),253,81,47,FAINT);
        for (int i=0;i<SUPPLIES.length;i++) {
            int y0=93+19*i;
            boolean usable=ready(i);
            drawRect(164,y0,300,y0+18,usable?(actionAt(x,y)==i?0xff35655f:0xff244846):0xff162329);
            label(tr("use."+i),185,y0+5,91,usable?PAPER:FAINT);
            String n=data.get(STOCK+i)>999?"999+":String.valueOf(data.get(STOCK+i));
            if (i==5 && data.get(COOLDOWN)>0) n=tr("seconds",data.get(COOLDOWN));
            label(n,297-fontRenderer.getStringWidth(n),y0+5,24,usable?OK:FAINT);
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(Programs.part(SUPPLIES[i]),166,y0+1);
            RenderHelper.disableStandardItemLighting();
        }
        int flags=data.get(FLAGS+selected);
        String info=flags==0?(data.get(selected)>0?tr("rest"):tr("fine")):symptoms(flags);
        label(info,10,208,289,flags!=0?WARN:FAINT);
    }

    private String symptoms(int flags) {
        List<String> names=new ArrayList<>();
        for (int bit=0;bit<4;bit++) if ((flags&(1<<bit))!=0) names.add(tr("flag."+bit));
        return String.join(" / ",names);
    }

    @Override public void drawScreen(int x,int y,float partial) {
        // The first window properties arrive after the GUI opens. Never move a manual selection.
        if (!focused) {
            int best=0;
            for (int i=0;i<SITES;i++) {
                int flags=data.get(FLAGS+i);
                int priority=data.get(i)+((flags&BLEED)!=0?500:0)+((flags&INFECTED)!=0?250:0)
                        +((flags&BROKEN)!=0?125:0)+((flags&OPEN)!=0?100:0);
                if (priority>best) { best=priority; selected=i; }
            }
            focused=best>0;
        }
        drawDefaultBackground();
        super.drawScreen(x,y,partial);
        int site=siteAt(x,y),action=actionAt(x,y);
        List<String> tip=new ArrayList<>();
        if (site>=0) {
            tip.add(tr("site."+site)+"  "+data.get(site)+"/100");
            if (data.get(FLAGS+site)!=0) tip.add(symptoms(data.get(FLAGS+site)));
            tip.add(tr("effect."+site));
        } else if (action>=0) {
            tip.add(Programs.part(SUPPLIES[action]).getDisplayName());
            tip.add(tr("hint."+action));
            if (action==5) tip.add(tr("risk",Math.min(100,data.get(LOAD)+CELL_LOAD),OVERDOSE));
            if (mc.player.isCreative()) tip.add(tr("creative"));
            else if (data.get(STOCK+action)==0) tip.add(tr("empty"));
        }
        if (!tip.isEmpty()) drawHoveringText(tip,x,y);
    }
}

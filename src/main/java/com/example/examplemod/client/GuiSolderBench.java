package com.example.examplemod.client;

import com.example.examplemod.pcb.Circuit;
import com.example.examplemod.pcb.SolderContainer;
import com.example.examplemod.pcb.TileSolderBench;
import com.example.examplemod.plant.Programs;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.example.examplemod.pcb.TileSolderBench.*;

@SideOnly(Side.CLIENT)
public final class GuiSolderBench extends GuiContainer {
    private static final int X=12, Y=22, PITCH=16, BAR=260, RANGE=38;
    private static final int GOLD=0xfffac66c, WHITE=0xffe6efeb, GREEN=0xff84e4a4, RED=0xffff8870, GREY=0xffa5bcc1;
    private static final Circuit[] TYPES=Circuit.values();
    private final SolderContainer data;
    private final TileSolderBench bench;
    private int brush=-1, lastCell=-1, heating=-1, heat, feedback, notice;
    private boolean captured, plan=true;
    private int choice, turn=1;

    private int placed(Circuit c) { return mounted(stack(WORK),c); }
    private boolean mounting(Circuit c) { return c!=null && bench.etched()!=null && placed(c)!=c.complete; }
    private int toolAt(int x,int y) {
        for (int i=0;i<4;i++) if (isPointInRegion(8,148+i*19,46,16,x,y)) return i;
        return -1;
    }

    private void rotate() {
        turn=turn%4+1;
        choice=turn;
    }

    public GuiSolderBench(SolderContainer container) {
        super(container);
        data=container;
        bench=data.bench;
        xSize=284;
        ySize=230;
    }

    private static String tr(String key,Object... values) { return I18n.format("pcb."+key,values); }
    private ItemStack stack(int i) { return data.getSlot(i).getStack(); }
    private void send(int action) { mc.playerController.sendEnchantPacket(data.windowId,action); }

    private int cell(int x,int y) {
        x-=guiLeft+X;
        y-=guiTop+Y;
        if (x<0 || y<0 || x>=Circuit.WIDTH*PITCH || y>=Circuit.HEIGHT*PITCH) return -1;
        return x/PITCH+y/PITCH*Circuit.WIDTH;
    }

    private Circuit preview(int mx,int my) {
        for (int i=0;i<TYPES.length;i++)
            if (isPointInRegion(234+20*(i%2),162+20*(i/2),16,16,mx,my)) return TYPES[i];
        return null;
    }

    private void stroke(int current) {
        if (current>=0 && current!=lastCell) {
            // Fill skips between mouse events on straight runs, never cut a diagonal corner.
            if (lastCell>=0 && (lastCell/Circuit.WIDTH==current/Circuit.WIDTH || lastCell%Circuit.WIDTH==current%Circuit.WIDTH)) {
                int step=(lastCell/Circuit.WIDTH==current/Circuit.WIDTH ? 1 : Circuit.WIDTH)*Integer.signum(current-lastCell);
                for (int i=lastCell+step;i!=current;i+=step) send(brush+i);
            }
            send(brush+current);
        }
        lastCell=current;
    }

    @Override protected void mouseClicked(int mx,int my,int button) throws IOException {
        if (captured) return;
        int cell=cell(mx,my);
        int tool=toolAt(mx,my);
        if (button==0 && tool>=0 && mc.player.inventory.getItemStack().isEmpty()) {
            captured=true;
            notice=0;
            if (bench.etched()==null) {
                if (tool==0) send(Circuit.ETCH);
                if (tool==1) send(Circuit.CLEAR);
            } else if (tool==3) plan=!plan;
            else if (tool==2) rotate();
            else choice=tool==0 ? 0 : turn;
            return;
        }
        if ((button==0 || button==1) && cell>=0 && mc.player.inventory.getItemStack().isEmpty()) {
            captured=true;
            notice=0;
            Circuit c=bench.layout();
            if (c==null) return;
            if (bench.etched()!=null) {
                int pad=c.padAt(cell);
                if (mounting(c)) {
                    if (button==1) rotate();
                    else if (pad>=0 && (placed(c)&(1<<pad))==0) {
                        if (!c.fits(pad,choice,placed(c))) send(pad*Circuit.CHOICES+choice);
                        else if (!stack(choice==0?RESISTOR:TRANSISTOR).isEmpty()) send(pad*Circuit.CHOICES+choice);
                    }
                } else if (button==0 && pad>=0 && bench.ready(c) && (joints(stack(WORK),c)&(1<<pad))==0) {
                    heating=pad;
                    heat=0;
                    send(Circuit.PRESS+pad);
                }
            } else if (Programs.is(stack(WORK),"copper_clad")) {
                brush=button==0 ? 0 : Circuit.ERASE;
                stroke(cell);
            }
            return;
        }
        super.mouseClicked(mx,my,button);
    }

    @Override protected void mouseClickMove(int x,int y,int button,long elapsed) {
        if (!captured) super.mouseClickMove(x,y,button,elapsed);
        else if (brush>=0) stroke(cell(x,y));
    }

    @Override protected void mouseReleased(int x,int y,int button) {
        if (!captured) {
            super.mouseReleased(x,y,button);
            return;
        }
        if (button!=(brush==Circuit.ERASE ? 1 : 0) && (brush>=0 || heating>=0)) return;
        if (heating>=0) send(Circuit.RELEASE);
        heating=brush=lastCell=-1;
        captured=false;
    }

    @Override public void updateScreen() {
        super.updateScreen();
        if (heating>=0) heat=Math.min(RANGE-1,heat+1);
        if (notice>0) notice--;
        if (feedback!=data.feedback()) {
            feedback=data.feedback();
            notice=24;
        }
    }

    private ItemStack hint(int i,Circuit c) {
        switch (i) {
            case MASK: return part(c==null ? "chip_mask" : c.mask);
            case WORK: return part("copper_clad");
            case GEL: return part("etching_gel");
            case IRON: return part("soldering_iron");
            case PART: return part(c==null ? "chip_die" : c.component);
            case SOLDER: return part("solder");
            case RESISTOR: return part("resistor");
            case TRANSISTOR: return part("transistor");
            default: return c==null ? ItemStack.EMPTY : part(c.result);
        }
    }

    private void rect(int x,int y,int w,int h,int color) {
        drawRect(guiLeft+x,guiTop+y,guiLeft+x+w,guiTop+y+h,color);
    }

    // Q's bright tab is the package key. The same mark appears on the tool palette.
    private void symbol(int x,int y,int type,boolean fitted) {
        int base=fitted ? 0xffc7b186 : 0xff85b8bd;
        if (type==0) {
            rect(x-5,y-1,11,2,base);
            rect(x-3,y-3,7,6,base);
            rect(x-2,y-3,1,6,0xff603d2e);
            rect(x,y-3,1,6,0xff943e30);
            rect(x+2,y-3,1,6,0xff473d39);
        } else {
            rect(x-3,y-3,7,7,fitted ? 0xff0f171c : 0xff436779);
            rect(x-2,y-2,4,1,0xff779094);
            int dx=type==2?1:type==4?-1:0, dy=type==3?1:type==1?-1:0;
            rect(x+dx*4-2*Math.abs(dy),y+dy*4-2*Math.abs(dx),1+4*Math.abs(dy),1+4*Math.abs(dx),WHITE);
        }
    }

    private void grid(Circuit c,int hover) {
        long tracks=c==null ? 0L : c.traces;
        boolean etched=bench.etched()!=null;
        long ink=etched ? tracks : data.drawing();
        int installed=etched ? placed(c) : 0;
        int progress=etched ? joints(stack(WORK),c) : 0;
        rect(X-2,Y-2,148,100,0xff0a1315);
        for (int cell=0;cell<Circuit.CELLS;cell++) {
            int col=cell%Circuit.WIDTH, row=cell/Circuit.WIDTH;
            int x=X+col*PITCH+8, y=Y+row*PITCH+8;
            rect(x-7,y-7,15,15,cell==hover ? 0xff457566 : 0xff19483d);
            int pad=c==null ? -1 : c.padAt(cell);
            long bit=1L<<cell;
            boolean wanted=(tracks&bit)!=0, drawn=(ink&bit)!=0;
            if (!wanted && !drawn) {
                rect(x-1,y-1,2,2,0xff487264);
                continue;
            }
            if (!wanted) {
                for (int k=-4;k<=4;k++) {
                    rect(x+k,y+k,2,2,RED);
                    rect(x+k,y-k,2,2,RED);
                }
                continue;
            }
            int copper=drawn ? 0xffe79549 : 0xff809987;
            int w=drawn ? 4 : 2;
            if (col>0 && (tracks&(bit>>>1))!=0) rect(x-8,y-w/2,8,w,copper);
            if (col<Circuit.WIDTH-1 && (tracks&(bit<<1))!=0) rect(x,y-w/2,8,w,copper);
            if (row>0 && (tracks&(bit>>>Circuit.WIDTH))!=0) rect(x-w/2,y-8,w,8,copper);
            if (row<Circuit.HEIGHT-1 && (tracks&(bit<<Circuit.WIDTH))!=0) rect(x-w/2,y,w,8,copper);
            if (pad<0) {
                rect(x-3,y-3,6,6,copper);
                if (!drawn) rect(x-2,y-2,4,4,0xff19483d);
            } else {
                boolean done=(progress&(1<<pad))!=0;
                rect(x-6,y-6,12,12,0xff102326);
                rect(x-5,y-5,10,10,done ? GREEN : drawn ? GOLD : copper);
                rect(x-3,y-3,6,6,done ? 0xff588879 : 0xff193431);
                boolean fitted=(installed&(1<<pad))!=0;
                if (etched && (fitted || plan)) {
                    rect(x-7,y-7,15,15,done ? GREEN : fitted ? GOLD : 0xff609298);
                    rect(x-6,y-6,13,13,fitted ? 0xff283a3c : 0xff234945);
                    symbol(x,y,c.footprint(pad),fitted);
                    if (done) {
                        rect(x-6,y+4,3,3,WHITE);
                        rect(x+4,y+4,3,3,WHITE);
                    }
                }
                if (etched && heating==pad) {
                    rect(x-2,y-2,4,4,c.hotEnough(heating,heat)?GREEN:RED);
                    for (int i=0;i<10;i++) rect(x+i,y-i,3,3,i<5?WHITE:0xff899497);
                    for (int i=10;i<17;i++) rect(x+i,y-i,5,5,0xff303c41);
                }
            }
        }
        rect(12,123,BAR,5,0xff111a1d);
        if (etched && installed!=c.complete) {
            rect(12,123,BAR*Integer.bitCount(installed)/c.contacts,5,0xff51bcbc);
        } else if (etched) {
            int target=heating>=0 ? heating : c.padAt(hover);
            int from=c.start(target)*BAR/RANGE, stop=(c.limit(target)+1)*BAR/RANGE;
            rect(12,123,from,5,0xff4589a6);
            rect(12+from,123,stop-from,5,0xff4bb879);
            rect(12+stop,123,BAR-stop,5,0xffbb563e);
            if (heating>=0) rect(12+heat*BAR/RANGE,121,3,9,WHITE);
        } else if (c!=null) {
            int count=Long.bitCount(tracks&ink);
            rect(12,123,BAR*count/Long.bitCount(tracks),5,(ink&~tracks)!=0?RED:GOLD);
        }
    }

    @Override protected void drawGuiContainerBackgroundLayer(float f,int mx,int my) {
        Circuit c=bench.layout();
        rect(0,0,xSize,ySize,0xff0c1215);
        rect(1,1,282,228,0xff68777a);
        rect(3,3,278,224,0xff273237);
        rect(6,5,272,14,0xff141e23);
        rect(6,5,3,14,GOLD);
        rect(6,143,272,1,0xff607077);
        grid(c,cell(mx,my));
        boolean ready=c!=null && data.drawing()==c.traces && !stack(GEL).isEmpty() && Programs.is(stack(WORK),"copper_clad");
        if (bench.etched()==null) {
            rect(8,148,46,16,ready ? 0xff236653 : 0xff3d494d);
            rect(8,167,46,16,0xff74463d);
        } else {
            for (int i=0;i<4;i++) rect(8,148+19*i,46,16,
                    i==(choice==0?0:1) || (i==3 && plan) ? 0xff236653 : 0xff3d494d);
            symbol(19,156,0,true);
            symbol(19,175,turn,true);
            int faults=strikes(stack(WORK),c);
            for (int i=0;i<c.tolerance;i++) rect(233+i*15,216,12,4,i<faults?RED:0xff61747b);
        }
        for (Slot slot:inventorySlots.inventorySlots) {
            rect(slot.xPos-1,slot.yPos-1,18,18,0xff12181b);
            rect(slot.xPos,slot.yPos,16,16,0xff475359);
        }
        RenderHelper.enableGUIStandardItemLighting();
        for (int i=0;i<SLOTS;i++) {
            Slot s=data.getSlot(i);
            if (s.getHasStack()) continue;
            ItemStack ghost=hint(i,c);
            if (ghost.isEmpty()) continue;
            itemRender.renderItemAndEffectIntoGUI(ghost,guiLeft+s.xPos,guiTop+s.yPos);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            rect(s.xPos,s.yPos,16,16,0x99121c22);
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
        }
        for (int i=0;i<TYPES.length;i++)
            itemRender.renderItemAndEffectIntoGUI(part(TYPES[i].mask),guiLeft+234+20*(i%2),guiTop+162+20*(i/2));
        RenderHelper.disableStandardItemLighting();
        GlStateManager.color(1F,1F,1F,1F);
    }

    private void label(String s,int mid,int y,int width,int color) {
        if (fontRenderer.getStringWidth(s)>width) s=fontRenderer.trimStringToWidth(s,width-6)+"…";
        fontRenderer.drawString(s,mid-fontRenderer.getStringWidth(s)/2,y,color);
    }

    private String status(Circuit c) {
        if (notice>0) return tr("event"+(feedback&7));
        if (c==null) return tr("start");
        if (bench.etched()==null) {
            if (stack(WORK).isEmpty()) return tr("blank");
            if ((data.drawing()&~c.traces)!=0) return tr("error");
            if (data.drawing()!=c.traces) return tr("draw");
            return tr(stack(GEL).isEmpty()?"gel":"etch");
        }
        if (mounting(c)) {
            int leftR=c.missing(placed(c),false),leftQ=c.missing(placed(c),true);
            if (choice==0 && leftR>0 && stack(RESISTOR).isEmpty()) return tr("need",part("resistor").getDisplayName());
            if (choice>0 && leftQ>0 && stack(TRANSISTOR).isEmpty()) return tr("need",part("transistor").getDisplayName());
            return tr("mount",leftR,leftQ);
        }
        for (int i=IRON;i<=SOLDER;i++) {
            if (stack(i).isEmpty() || (i==PART && !Programs.is(stack(i),c.component)))
                return tr("need",hint(i,c).getDisplayName());
        }
        if (!bench.ready(c)) return tr("full");
        if (heating<0) return tr("hold");
        return tr(heat<c.start(heating) ? "wait" : heat>c.limit(heating) ? "event2" : "release");
    }

    @Override protected void drawGuiContainerForegroundLayer(int x,int y) {
        Circuit c=bench.layout();
        boolean etched=bench.etched()!=null;
        label(c==null ? I18n.format("tile.examplemod.solder_bench.name") : part(c.result).getDisplayName(),85,8,144,WHITE);
        label(tr(!etched?"stage1":mounting(c)?"stage2":"stage3"),219,8,110,GOLD);
        for (int i=0;i<SLOTS;i++) label(tr("slot"+i),data.getSlot(i).xPos+8,data.getSlot(i).yPos-11,38,GREY);
        if (!etched) {
            label(tr("button"),31,152,45,WHITE);
            label(tr("reset"),31,171,45,WHITE);
            label(tr("legend1"),31,192,46,GOLD);
            label(tr("legend2"),31,209,46,RED);
        } else {
            label("R",39,152,18,WHITE);
            label("Q",39,171,18,WHITE);
            label(tr("rotate"),31,190,45,WHITE);
            label(tr("plan"),31,209,45,plan?GREEN:WHITE);
        }
        int event=feedback&7;
        int color=notice>0 && heating<0 ? (event==3 || event==4 ? GREEN : RED) :
                heating>=0 && c!=null ? (c.hotEnough(heating,heat)?GREEN:heat>c.limit(heating)?RED:WHITE) : WHITE;
        label(status(c),142,132,270,color);
        label(tr("masks"),252,151,46,GREY);
        if (etched) {
            int count=Integer.bitCount(mounting(c)?placed(c):joints(stack(WORK),c));
            label(count+" / "+c.contacts,252,203,46,WHITE);
        } else label(tr("hover"),252,206,46,GOLD);
    }

    @Override public void drawScreen(int x,int y,float p) {
        drawDefaultBackground();
        super.drawScreen(x,y,p);
        renderHoveredToolTip(x,y);
        List<String> lines=new ArrayList<>();
        Circuit c=preview(x,y);
        if (c!=null) {
            lines.add(part(c.mask).getDisplayName());
            lines.add(tr("makes",part(c.result).getDisplayName()));
            lines.add(tr("cost",part(c.component).getDisplayName(),c.contacts));
            lines.add(I18n.format("chem.tip."+c.mask));
            lines.add(tr("parts",c.missing(0,false),c.missing(0,true)));
        } else if (bench.etched()!=null && isPointInRegion(232,202,44,20,x,y)) {
            Circuit board=bench.etched();
            lines.add(tr("damage",strikes(stack(WORK),board),board.tolerance));
            lines.add(tr("risk"));
        } else if (bench.etched()!=null && toolAt(x,y)>=0) {
            lines.add(tr("tool"+toolAt(x,y)));
        } else if (bench.etched()==null && toolAt(x,y)==1) {
            lines.add(tr("clear"));
        } else if (bench.etched()!=null && mounting(bench.etched()) && plan) {
            int pad=bench.etched().padAt(cell(x,y));
            if (pad>=0) {
                int type=bench.etched().footprint(pad);
                lines.add(tr("orient"+type));
            } else slotTip(x,y,lines);
        } else slotTip(x,y,lines);
        if (!lines.isEmpty()) drawHoveringText(lines,x,y);
    }

    private void slotTip(int x,int y,List<String> lines) {
        for (int i=0;i<SLOTS;i++) {
            Slot s=data.getSlot(i);
            if (s.getHasStack() || !isPointInRegion(s.xPos,s.yPos,16,16,x,y)) continue;
            ItemStack ghost=hint(i,bench.layout());
            if (ghost.isEmpty()) continue;
            lines.add(ghost.getDisplayName());
            String key="chem.tip."+ghost.getItem().getRegistryName().getPath();
            String tip=I18n.format(key);
            if (!tip.equals(key)) lines.add(tip);
        }
    }
}

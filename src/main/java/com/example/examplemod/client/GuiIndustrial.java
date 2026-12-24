package com.example.examplemod.client;

import com.example.examplemod.container.ContainerIndustrial;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import com.example.examplemod.workshop.Machine;
import com.example.examplemod.workshop.WorkshopRecipes;
import com.example.examplemod.workshop.WorkshopRecipes.Process;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;
import java.util.Map;

import static com.example.examplemod.container.ContainerIndustrial.*;

@SideOnly(Side.CLIENT)
public final class GuiIndustrial extends GuiContainer {
    private static final int TEXT = 0xF5EFE1, DIM = 0xAFBFCA, COPPER = 0xFFB36B, AQUA = 0x6FD9EE;
    private final ContainerIndustrial data;
    private final Machine kind;
    private GuiButton control, filter, previous, next;

    public GuiIndustrial(ContainerIndustrial data) {
        super(data);
        this.data = data;
        kind = data.kind();
        xSize = 214;
        ySize = 218;
    }

    private int v(int field) { return data.value(field); }
    private static String tr(String key) { return I18n.format("gui.examplemod." + key); }

    private GuiButton button(int id, int x, int y, int width, String label) {
        GuiButton b = new GuiButton(id, guiLeft + x, guiTop + y, width, 16, label);
        buttonList.add(b);
        return b;
    }

    @Override public void initGui() {
        super.initGui();
        buttonList.clear();
        if (kind == null) {
            control = button(0, 49, 96, 93, "");
            filter = button(1, 145, 96, 58, "");
        } else {
            control = button(0, 152, 6, 53, "");
            if (WorkshopRecipes.count(kind) > 1) {
                previous = button(1, 11, 28, 17, "<");
                next = button(2, 186, 28, 17, ">");
            }
        }
    }

    @Override protected void actionPerformed(GuiButton b) {
        if (b.enabled) mc.playerController.sendEnchantPacket(inventorySlots.windowId, b.id);
    }

    private void label(String value, int x, int y, int color, int width) {
        if (fontRenderer.getStringWidth(value) > width)
            value = fontRenderer.trimStringToWidth(value, width - fontRenderer.getStringWidth("...")) + "...";
        fontRenderer.drawString(value, x, y, color);
    }

    private void bar(int x, int y, int w, int h, int value, int max, int color) {
        drawRect(x, y, x + w, y + h, 0xFF11181C);
        int pixels = Math.min(w - 2, Math.max(0, (int) ((long) (w - 2) * value / max)));
        if (pixels > 0) drawRect(x + 1, y + 1, x + 1 + pixels, y + h - 1, 0xFF000000 | color);
    }

    @Override protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        drawRect(x, y, x + xSize, y + ySize, 0xFF101316);
        drawRect(x+1, y+1, x+xSize-1, y+ySize-1, 0xFF59636A);
        drawRect(x+3, y+3, x+xSize-3, y+ySize-3, 0xFF283036);
        drawRect(x+5, y+5, x+209, y+23, 0xFF161E23);
        drawRect(x+5, y+5, x+8, y+23, 0xFFCA7D45);
        drawRect(x+7, y+119, x+207, y+120, 0xFF536068);
        for (Slot slot : inventorySlots.inventorySlots) {
            int sx = x + slot.xPos, sy = y + slot.yPos;
            drawRect(sx-1, sy-1, sx+17, sy+17, 0xFF626D73);
            drawRect(sx-1, sy-1, sx+16, sy+16, 0xFF10161A);
            drawRect(sx, sy, sx+16, sy+16, 0xFF414B51);
        }
        if (kind != null && kind.processesItems()) {
            RenderHelper.enableGUIStandardItemLighting();
            Process recipe = WorkshopRecipes.get(kind, v(PROGRAM));
            for (int i = 0; i <= kind.inputs; i++) {
                Slot slot = inventorySlots.getSlot(i);
                if (slot.getHasStack()) continue;
                ItemStack hint = i == kind.inputs ? recipe.output : recipe.inputs[i];
                int sx = x + slot.xPos, sy = y + slot.yPos;
                itemRender.renderItemAndEffectIntoGUI(hint, sx, sy);
                itemRender.renderItemOverlayIntoGUI(fontRenderer, hint, sx, sy, null);
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                drawRect(sx, sy, sx+16, sy+16, 0x88121C22);
                GlStateManager.enableDepth();
                GlStateManager.enableLighting();
            }
            RenderHelper.disableStandardItemLighting();
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private Fluid fluid(int id) {
        if (id == 0) return null;
        for (Map.Entry<Fluid, Integer> entry : FluidRegistry.getRegisteredFluidIDs().entrySet()) {
            if (entry.getValue() == id - 1) return entry.getKey();
        }
        return null;
    }

    private String name(Fluid f) {
        return f == null ? tr("empty") : f.getLocalizedName(new FluidStack(f, 1000));
    }

    private void tankPanel() {
        Fluid liquid = fluid(v(TYPE)), locked = fluid(v(FILTER));
        int amount = v(AMOUNT);
        int color = liquid == FluidRegistry.WATER ? 0x468EE5 : liquid == null ? AQUA : liquid.getColor();
        drawRect(11, 29, 42, 113, 0xFF9F7451);
        drawRect(13, 31, 40, 111, 0xFF10191E);
        int height = amount == 0 ? 0 : Math.max(1, 78 * amount / 16000);
        if (height > 0) drawRect(14, 110-height, 39, 110, 0xFF000000 | color);
        for (int i = 0; i <= 16; i++) {
            int y = 109 - 77 * i / 16;
            drawRect(14, y, i % 4 == 0 ? 24 : 19, y+1, 0xBBD8F2F9);
        }
        label(name(liquid), 51, 31, AQUA, 150);
        label(amount + " / 16000 mB   " + (amount * 100 / 16000) + "%", 51, 45, TEXT, 151);
        label(tr("free") + " " + (16000-amount) + " mB", 51, 58, DIM, 151);
        label(tr("temp") + " " + (liquid == null ? "--" : v(TEMP) + " K"), 51, 70, DIM, 151);
        label(tr("filter") + " " + (locked == null ? tr("any") : name(locked)), 51, 82, COPPER, 152);
    }

    private void machinePanel() {
        int status = v(STATE);
        if (kind == Machine.BOILER) {
            label(tr("heat") + " " + (20 + 80 * v(HEAT) / TileEntityWorkshop.HEAT_MAX) + " °C", 12, 31, COPPER, 93);
            label(tr("burn") + " " + (v(FUEL) / 20) + " s", 111, 31, DIM, 95);
            label(tr("fuel"), 10, 78, DIM, 37);
            int[] fields = {AMOUNT, RETURN, STEAM};
            int[] sizes = {8000, 2000, 8000};
            String[] keys = {"water", "return", "steam"};
            for (int i = 0; i < 3; i++) {
                int y = 47 + i * 16;
                label(tr(keys[i]), 49, y, DIM, 65);
                label(v(fields[i]) + "/" + sizes[i] + " mB", 116, y, TEXT, 89);
                bar(49, y+9, 154, 4, v(fields[i]), sizes[i], i == 2 ? TEXT : AQUA);
            }
        } else if (kind == Machine.CONDENSER) {
            int in = TileEntityWorkshop.CONDENSER_INPUT, out = TileEntityWorkshop.CONDENSER_OUTPUT;
            label(tr("condenserIn"), 12, 30, DIM, 102);
            label(v(RETURN) + " / 2000 mB", 116, 30, TEXT, 88);
            bar(12, 40, 190, 6, v(RETURN), 2000, 0xA8BAC7);
            label(tr("condenserOut"), 12, 51, DIM, 102);
            label(v(AMOUNT) + " / 8000 mB", 116, 51, TEXT, 88);
            bar(12, 61, 190, 6, v(AMOUNT), 8000, 0x468EE5);
            label(tr("yield") + " " + out * 100 / in + "%", 12, 75, AQUA, 93);
            label(in + " mB -> " + out + " mB", 116, 75, TEXT, 88);
            bar(12, 88, 190, 7, v(TIME), TileEntityWorkshop.CONDENSER_TICKS, AQUA);
        } else {
            if (kind.processesItems()) {
                Process p = WorkshopRecipes.get(kind, v(PROGRAM));
                label(p.output.getDisplayName(), 33, 32, TEXT, 149);
                bar(109, 59, 47, 9, v(TIME), p.ticks, COPPER);
                label(v(TIME) * 100 / p.ticks + "%", 117, 70, DIM, 38);
                label(p.fe + " FE/t", 145, 85, COPPER, 60);
            } else if (kind == Machine.PUMP) {
                label(tr("intake"), 12, 32, DIM, 191);
                label(tr("water") + " " + v(AMOUNT) + " / 8000 mB", 12, 49, AQUA, 190);
                bar(12, 61, 190, 8, v(AMOUNT), 8000, AQUA);
                label("250 mB/s   8 FE/t", 12, 72, DIM, 188);
            } else if (kind == Machine.DYNAMO) {
                label(tr("turnHint"), 12, 32, DIM, 190);
                label(tr("drive") + "   " + TileEntityWorkshop.DYNAMO_FE + " FE/t", 12, 50, TEXT, 190);
                bar(12, 65, 190, 8, v(TIME), TileEntityWorkshop.WIND_TICKS, AQUA);
            } else {
                label(tr("reserve"), 12, 34, DIM, 191);
                label(tr("limit") + " 256 FE/t", 12, 51, TEXT, 190);
                label(v(POWER) * 100 / kind.capacity + "%", 12, 68, COPPER, 190);
            }
            label(v(POWER) + " / " + kind.capacity + " FE", 12, 85, TEXT, 130);
            bar(12, 95, 190, 6, v(POWER), kind.capacity, COPPER);
        }
        label(tr("status." + status), 12, 105, status == 1 ? 0x88DEA2 : DIM, 192);
    }

    @Override protected void drawGuiContainerForegroundLayer(int x, int y) {
        String block = kind == null ? "fluid_tank" : kind.id;
        label(I18n.format("tile.examplemod." + block + ".name"), 12, 10, TEXT, 137);
        if (kind == null) tankPanel();
        else machinePanel();
        label(I18n.format("container.inventory"), 27, 123, DIM, 160);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (kind == null) {
            control.displayString = tr("mode." + v(MODE));
            filter.displayString = tr(v(FILTER) == 0 ? "lock" : "unlock");
            filter.enabled = v(FILTER) == 0 ? v(AMOUNT) > 0 : v(AMOUNT) == 0;
        } else {
            control.displayString = tr(v(ENABLED) == 1 ? "stop" : "start");
            if (previous != null) previous.enabled = next.enabled = data.inputsEmpty();
        }
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        if (kind == null && filter.isMouseOver() && !filter.enabled) {
            drawHoveringText(Collections.singletonList(tr(v(FILTER) == 0 ? "fillFirst" : "drainFirst")), mouseX, mouseY);
        } else if (previous != null && !previous.enabled && (previous.isMouseOver() || next.isMouseOver())) {
            drawHoveringText(Collections.singletonList(tr("clearFirst")), mouseX, mouseY);
        }
        if (kind != null && kind.processesItems()) {
            Process p = WorkshopRecipes.get(kind, v(PROGRAM));
            for (int i = 0; i <= kind.inputs; i++) {
                Slot slot = inventorySlots.getSlot(i);
                if (!slot.getHasStack() && isPointInRegion(slot.xPos, slot.yPos, 16, 16, mouseX, mouseY)) {
                    ItemStack hint = i == kind.inputs ? p.output : p.inputs[i];
                    drawHoveringText(Collections.singletonList(hint.getCount() + " x " + hint.getDisplayName()), mouseX, mouseY);
                }
            }
        }
    }
}

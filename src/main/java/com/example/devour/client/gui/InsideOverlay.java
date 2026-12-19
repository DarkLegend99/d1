package com.example.devour.client.gui;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.prey.PreyHandler;
import com.example.devour.prey.PreyData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class InsideOverlay implements IGuiOverlay {
    @Override public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc=Minecraft.getInstance(); if(mc.player==null||mc.options.hideGui)return;
        PreyData data=mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null); if(data==null||!data.active())return;
        int edge=70;
        graphics.fillGradient(0,0,width,edge,0x90301018,0x00301018);
        graphics.fillGradient(0,height-edge,width,height,0x00301018,0x90301018);
        graphics.fillGradient(0,0,edge,height,0x70301018,0x00301018);
        graphics.fillGradient(width-edge,0,width,height,0x00301018,0x70301018);
        if(data.phase==PreyData.MOUTH){float k=data.progress();int radius=Math.round(Mth.lerp(k,height*0.55f,height*0.12f));graphics.fill(0,0,width,Math.max(0,height/2-radius),0xE0100810);graphics.fill(0,Math.min(height,height/2+radius),width,height,0xE0100810);}
        String stage=Component.translatable("gui.devour.inside."+data.phase).getString();
        graphics.drawCenteredString(mc.font,stage,width/2,24,0xFFE0B0);
        if(data.phase==PreyData.STOMACH) bar(graphics,width/2-60,38,120,data.digest,0xFFC06060,Component.translatable("gui.devour.digestion",Math.round(data.digest*100)).getString());
        float escape=Mth.clamp(data.struggle/PreyHandler.need(data.phase),0f,1f);
        bar(graphics,width/2-60,height-62,120,escape,0xFF70C080,Component.translatable("gui.devour.escape",Math.round(escape*100)).getString());
        graphics.drawCenteredString(mc.font,Component.translatable("gui.devour.inside_hint."+data.phase),width/2,height-44,0xCCCCCC);
    }
    private void bar(GuiGraphics graphics,int x,int y,int width,float amount,int color,String label){
        graphics.fill(x,y,x+width,y+7,0xA0101018); graphics.fill(x,y,x+Math.round(width*amount),y+7,color);
        graphics.drawString(Minecraft.getInstance().font,label,x,y-10,0xDDDDDD,false);
    }
}

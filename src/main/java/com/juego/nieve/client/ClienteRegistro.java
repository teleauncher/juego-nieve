package com.juego.nieve.client;

import com.juego.nieve.EstadoCliente;
import com.juego.nieve.Juego;
import com.juego.nieve.JuegoNieve;
import com.juego.nieve.Red;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = JuegoNieve.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClienteRegistro {

    @SubscribeEvent
    public static void dibujantes(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(JuegoNieve.CARRITO.get(), CarritoRenderer::new);
    }

    @SubscribeEvent
    public static void pantalla(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("estado", ClienteRegistro::dibujar);
    }

    @SubscribeEvent
    public static void preparar(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ItemProperties.register(JuegoNieve.ARCO_NIEVE.get(), new ResourceLocation("pull"),
                    (stack, level, usuario, semilla) -> usuario == null || usuario.getUseItem() != stack ? 0.0F
                            : (stack.getUseDuration() - usuario.getUseItemRemainingTicks()) / 20.0F);
            ItemProperties.register(JuegoNieve.ARCO_NIEVE.get(), new ResourceLocation("pulling"),
                    (stack, level, usuario, semilla) -> usuario != null && usuario.isUsingItem()
                            && usuario.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }

    private static void dibujar(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int alto) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        Red.Estado e = EstadoCliente.de(mc.player.getUUID());
        if (e == null) {
            return;
        }
        if (e.congelado()) {
            g.fill(0, 0, ancho, alto, 0x5566CCFF);
            g.drawCenteredString(mc.font, "¡CONGELADO! Pulsa ESPACIO muchas veces: "
                    + e.progreso() + "/" + Juego.PULSACIONES, ancho / 2, alto / 2 - 30, 0xFFFFFF);
        }
        g.drawString(mc.font, "Vidas: " + e.vidas() + "/" + Juego.VIDAS, 10, 10, 0xFF5555);
        g.drawString(mc.font, "Calor: " + e.calor() + "%", 10, 22, 0xFFFFFF);
        g.fill(10, 34, 112, 42, 0xFF000000);
        int color = e.calor() > 30 ? 0xFFFF8800 : 0xFF33AAFF;
        g.fill(11, 35, 11 + e.calor(), 41, color);
    }
}

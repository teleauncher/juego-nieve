package com.juego.nieve.client;

import com.juego.nieve.CarritoEntity;
import com.juego.nieve.EstadoCliente;
import com.juego.nieve.JuegoNieve;
import com.juego.nieve.Red;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = JuegoNieve.ID, value = Dist.CLIENT)
public class ClienteEventos {
    private static boolean espacioAntes;

    @SubscribeEvent
    public static void teclas(MovementInputUpdateEvent e) {
        Input input = e.getInput();
        boolean nuevaPulsacion = input.jumping && !espacioAntes;
        espacioAntes = input.jumping;

        if (EstadoCliente.congelado(e.getEntity().getUUID())) {
            if (nuevaPulsacion) {
                Red.enviarEscapar();
            }
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        } else if (e.getEntity().getVehicle() instanceof CarritoEntity carrito) {
            if (nuevaPulsacion) {
                carrito.impulsar();
            }
            input.jumping = false;
        }
    }

    @SubscribeEvent
    public static void bloqueDeHielo(RenderPlayerEvent.Post e) {
        if (!EstadoCliente.congelado(e.getEntity().getUUID())) {
            return;
        }
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(-0.6, 0.0, -0.6);
        pose.scale(1.2F, 2.1F, 1.2F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.ICE.defaultBlockState(), pose,
                e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }

    @SubscribeEvent
    public static void salir(ClientPlayerNetworkEvent.LoggingOut e) {
        EstadoCliente.limpiar();
    }
}

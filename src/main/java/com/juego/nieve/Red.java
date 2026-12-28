package com.juego.nieve;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Mensajes entre el servidor y los jugadores. */
public class Red {
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(JuegoNieve.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Estado(UUID id, boolean activo, int vidas, int calor, boolean congelado, int progreso) {
    }

    public record Escapar() {
    }

    public static void registrar() {
        CANAL.registerMessage(0, Estado.class, Red::escribir, Red::leer, Red::recibirEstado);
        CANAL.registerMessage(1, Escapar.class, (m, b) -> { }, b -> new Escapar(), Red::recibirEscapar);
    }

    public static void enviarATodos(Estado estado) {
        CANAL.send(PacketDistributor.ALL.noArg(), estado);
    }

    public static void enviarEscapar() {
        CANAL.sendToServer(new Escapar());
    }

    private static void escribir(Estado e, FriendlyByteBuf b) {
        b.writeUUID(e.id());
        b.writeBoolean(e.activo());
        b.writeInt(e.vidas());
        b.writeInt(e.calor());
        b.writeBoolean(e.congelado());
        b.writeInt(e.progreso());
    }

    private static Estado leer(FriendlyByteBuf b) {
        return new Estado(b.readUUID(), b.readBoolean(), b.readInt(), b.readInt(), b.readBoolean(), b.readInt());
    }

    private static void recibirEstado(Estado e, Supplier<NetworkEvent.Context> contexto) {
        contexto.get().enqueueWork(() -> EstadoCliente.recibir(e));
        contexto.get().setPacketHandled(true);
    }

    private static void recibirEscapar(Escapar m, Supplier<NetworkEvent.Context> contexto) {
        ServerPlayer player = contexto.get().getSender();
        contexto.get().enqueueWork(() -> {
            if (player != null) {
                Juego.forcejear(player);
            }
        });
        contexto.get().setPacketHandled(true);
    }
}

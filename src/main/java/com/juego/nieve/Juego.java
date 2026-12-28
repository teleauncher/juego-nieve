package com.juego.nieve;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Reglas del juego: vidas, calor y congelacion. */
public class Juego {
    public static final int VIDAS = 5;
    public static final int PULSACIONES = 15;
    private static final float ENFRIAR = 100.0F / (180 * 20); // de 100 a 0 en 3 minutos
    private static final float CALENTAR = 0.5F;              // de 0 a 100 en 10 segundos
    private static final float CALOR_AL_SALIR = 30.0F;
    private static final int INMUNIDAD = 5 * 20;

    public static class Jugador {
        int vidas = VIDAS;
        float calor = 100.0F;
        boolean congelado;
        boolean porFrio;
        boolean fogata;
        int pulsaciones;
        int inmunidad;
        int proteccion;
        double x, z;
    }

    private static final Map<UUID, Jugador> JUGADORES = new HashMap<>();

    public static Jugador de(ServerPlayer p) {
        return JUGADORES.get(p.getUUID());
    }

    public static int iniciar(MinecraftServer server) {
        detener(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) {
                continue;
            }
            Jugador j = new Jugador();
            JUGADORES.put(p.getUUID(), j);
            p.setHealth(p.getMaxHealth());
            dar(p, JuegoNieve.ARCO_NIEVE.get());
            dar(p, JuegoNieve.CARRITO_ITEM.get());
            enviar(p, j);
            p.sendSystemMessage(Component.literal("¡Empieza el juego! Tienes " + VIDAS + " vidas."));
        }
        return JUGADORES.size();
    }

    public static void detener(MinecraftServer server) {
        for (UUID id : JUGADORES.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.clearFire();
            }
            Red.enviarATodos(new Red.Estado(id, false, 0, 0, false, 0));
        }
        JUGADORES.clear();
    }

    public static void olvidar() {
        JUGADORES.clear();
    }

    public static void quitar(ServerPlayer p) {
        if (JUGADORES.remove(p.getUUID()) != null) {
            Red.enviarATodos(new Red.Estado(p.getUUID(), false, 0, 0, false, 0));
        }
    }

    private static void dar(ServerPlayer p, Item objeto) {
        if (!p.getInventory().contains(new ItemStack(objeto))) {
            p.getInventory().add(new ItemStack(objeto));
        }
    }

    public static void enviar(ServerPlayer p, Jugador j) {
        Red.enviarATodos(new Red.Estado(p.getUUID(), true, j.vidas, (int) Math.ceil(j.calor),
                j.congelado, j.pulsaciones));
    }

    public static void perderVida(ServerPlayer p, Jugador j) {
        if (j.vidas <= 0) {
            return;
        }
        j.vidas--;
        j.proteccion = 20; // 1 segundo, para que un mismo golpe no quite varias vidas
        p.sendSystemMessage(Component.literal("Te quedan " + j.vidas + " vidas."));
        enviar(p, j);
    }

    public static void congelar(ServerPlayer p, boolean porFrio) {
        Jugador j = de(p);
        if (j == null || j.congelado || j.inmunidad > 0) {
            return;
        }
        j.congelado = true;
        j.porFrio = porFrio;
        j.pulsaciones = 0;
        p.stopRiding();
        p.stopUsingItem();
        j.x = p.getX();
        j.z = p.getZ();
        sonido(p, true);
        perderVida(p, j);
    }

    public static void forcejear(ServerPlayer p) {
        Jugador j = de(p);
        if (j == null || !j.congelado) {
            return;
        }
        j.pulsaciones++;
        if (j.pulsaciones >= PULSACIONES) {
            j.congelado = false;
            j.pulsaciones = 0;
            j.inmunidad = INMUNIDAD;
            if (j.porFrio) {
                j.calor = CALOR_AL_SALIR;
            }
            sonido(p, false);
        }
        enviar(p, j);
    }

    private static void sonido(ServerPlayer p, boolean congelar) {
        p.level().playSound(null, p.blockPosition(),
                congelar ? SoundEvents.PLAYER_HURT_FREEZE : SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void tick(ServerPlayer p) {
        Jugador j = de(p);
        if (j == null || !p.isAlive() || p.isSpectator()) {
            return;
        }
        if (j.vidas <= 0) {
            quitar(p);
            p.clearFire();
            p.sendSystemMessage(Component.literal("Te has quedado sin vidas."));
            p.kill();
            return;
        }
        if (j.proteccion > 0) {
            j.proteccion--;
        }
        if (j.inmunidad > 0) {
            j.inmunidad--;
            // Llamas solo visuales (el dano por fuego se cancela en Eventos)
            p.setRemainingFireTicks(5);
            if (j.inmunidad == 0) {
                p.clearFire();
            }
        }
        if (j.congelado) {
            double dx = p.getX() - j.x;
            double dz = p.getZ() - j.z;
            if (dx * dx + dz * dz > 0.25) {
                p.connection.teleport(j.x, p.getY(), j.z, p.getYRot(), p.getXRot());
            }
        } else {
            if (p.tickCount % 10 == 0) {
                j.fogata = hayFogata(p);
            }
            if (j.fogata) {
                j.calor = Math.min(100.0F, j.calor + CALENTAR);
            } else {
                j.calor = Math.max(0.0F, j.calor - ENFRIAR);
            }
            if (j.calor <= 0.0F) {
                congelar(p, true);
            }
        }
        if (p.tickCount % 5 == 0) {
            enviar(p, j);
        }
    }

    private static boolean hayFogata(ServerPlayer p) {
        BlockPos centro = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(centro.offset(-3, -1, -3), centro.offset(3, 1, 3))) {
            BlockState estado = p.level().getBlockState(pos);
            if (estado.getBlock() instanceof CampfireBlock && estado.getValue(CampfireBlock.LIT)) {
                return true;
            }
        }
        return false;
    }
}

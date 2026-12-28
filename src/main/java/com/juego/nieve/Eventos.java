package com.juego.nieve;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = JuegoNieve.ID)
public class Eventos {

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("juego")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("iniciar").executes(c -> {
                    int n = Juego.iniciar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Juego iniciado con " + n + " jugador(es)."), true);
                    return n;
                }))
                .then(Commands.literal("detener").executes(c -> {
                    Juego.detener(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Juego detenido."), true);
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) {
            Juego.tick(p);
        }
    }

    @SubscribeEvent
    public static void impacto(ProjectileImpactEvent e) {
        Projectile bola = e.getProjectile();
        if (!bola.level().isClientSide
                && bola.getPersistentData().getBoolean(ArcoNieveItem.MARCA)
                && e.getRayTraceResult() instanceof EntityHitResult golpe
                && golpe.getEntity() instanceof ServerPlayer objetivo
                && objetivo != bola.getOwner()) {
            Juego.congelar(objetivo, false);
        }
    }

    @SubscribeEvent
    public static void ataque(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Juego.Jugador j = Juego.de(p);
            if (j != null && j.inmunidad > 0 && e.getSource().is(DamageTypes.ON_FIRE)) {
                e.setCanceled(true);
            }
        }
    }

    /** Durante el juego el dano quita vidas en lugar de corazones. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dano(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0
                || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        Juego.Jugador j = Juego.de(p);
        if (j == null) {
            return;
        }
        e.setAmount(0);
        if (j.proteccion == 0) {
            Juego.perderVida(p, j);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void muerte(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Juego.quitar(p);
        }
    }

    // Un jugador congelado no puede atacar ni usar objetos
    private static boolean congelado(Entity entidad) {
        if (entidad instanceof ServerPlayer p) {
            Juego.Jugador j = Juego.de(p);
            return j != null && j.congelado;
        }
        return EstadoCliente.congelado(entidad.getUUID());
    }

    @SubscribeEvent
    public static void golpear(AttackEntityEvent e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void usarObjeto(PlayerInteractEvent.RightClickItem e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void usarBloque(PlayerInteractEvent.RightClickBlock e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void usarEntidad(PlayerInteractEvent.EntityInteract e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void apagar(ServerStoppedEvent e) {
        Juego.olvidar();
    }
}

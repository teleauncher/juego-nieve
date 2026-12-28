package com.juego.nieve;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Carrito montable: avanza hacia donde miras cada vez que pulsas espacio. */
public class CarritoEntity extends Entity {
    private static final double IMPULSO = 0.15;
    private static final double MAXIMA = 0.6;
    private static final double FRENO = 0.93;

    private double velocidad;
    private int pasos;
    private double destinoX, destinoY, destinoZ;
    private float destinoGiro;

    public CarritoEntity(EntityType<? extends CarritoEntity> tipo, Level level) {
        super(tipo, level);
        setMaxUpStep(1.0F);
    }

    public void impulsar() {
        if (onGround()) {
            velocidad = Math.min(MAXIMA, velocidad + IMPULSO);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isControlledByLocalInstance()) {
            pasos = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            LivingEntity piloto = getControllingPassenger();
            if (piloto != null) {
                setYRot(piloto.getYRot());
            } else {
                velocidad = 0;
            }
            Vec3 frente = Vec3.directionFromRotation(0.0F, getYRot());
            double caida = Math.max(getDeltaMovement().y - 0.08, -1.5);
            setDeltaMovement(frente.x * velocidad, caida, frente.z * velocidad);
            move(MoverType.SELF, getDeltaMovement());
            velocidad *= FRENO;
            if (horizontalCollision) {
                velocidad *= 0.5;
            }
        } else {
            setDeltaMovement(Vec3.ZERO);
            if (pasos > 0) {
                setPos(getX() + (destinoX - getX()) / pasos,
                        getY() + (destinoY - getY()) / pasos,
                        getZ() + (destinoZ - getZ()) / pasos);
                setYRot(destinoGiro);
                pasos--;
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float giro, float inclinacion, int n, boolean teleport) {
        destinoX = x;
        destinoY = y;
        destinoZ = z;
        destinoGiro = giro;
        pasos = Math.max(1, n);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity vivo ? vivo : null;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || isVehicle()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        if (!level().isClientSide && !isRemoved() && !isVehicle() && fuente.getEntity() instanceof Player p) {
            if (!p.getAbilities().instabuild) {
                spawnAtLocation(JuegoNieve.CARRITO_ITEM.get());
            }
            discard();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag datos) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag datos) {
    }
}

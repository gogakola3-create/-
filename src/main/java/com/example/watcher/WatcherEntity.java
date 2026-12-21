package com.example.watcher;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WatcherEntity extends Monster {

    public static final float ATTACK_DAMAGE = 6.0F;
    private static final int ATTACK_COOLDOWN_TICKS = 20;

    private int ambientTimer = 0;
    private int attackCooldown = 0;
    private boolean scared = false;

    public WatcherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 9999.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE);
    }

    @Override
    protected void registerGoals() {
        // Movement is controlled manually in tick().
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (attackCooldown > 0) attackCooldown--;

        Player nearest = this.level().getNearestPlayer(this, 48.0D);
        if (nearest == null) return;

        if (nearest instanceof ServerPlayer sp) {
            ambientTimer++;
            if (ambientTimer > 200 && this.random.nextFloat() < 0.4F) {
                ambientTimer = 0;
                sp.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 1.0F, 0.6F);
            }
        }

        double dist = this.distanceTo(nearest);
        boolean seen = isLookedAtBy(nearest);

        if (dist > 8.0D) scared = false;

        if (seen) {
            this.getNavigation().stop();
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        this.getNavigation().moveTo(nearest, 1.0D);

        if (!scared && dist < 4.0D && nearest instanceof ServerPlayer sp) {
            scared = true;
            jumpscare(sp);
            return;
        }

        if (scared && dist < 2.5D && attackCooldown == 0) {
            nearest.hurt(this.damageSources().mobAttack(this), ATTACK_DAMAGE);
            attackCooldown = ATTACK_COOLDOWN_TICKS;
        }
    }

    private boolean isLookedAtBy(Player player) {
        Vec3 toWatcher = this.position().add(0, 1.6D, 0)
                .subtract(player.getEyePosition()).normalize();
        Vec3 look = player.getLookAngle();
        return look.dot(toWatcher) > 0.7D;
    }

    private void jumpscare(ServerPlayer sp) {
        sp.connection.send(new ClientboundSetTitlesAnimationPacket(0, 30, 20));
        sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§4§lОН ЗДЕСЬ")));
        sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7не оборачивайся")));

        sp.playNotifySound(SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 2.0F, 0.5F);
        sp.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 2.0F, 0.3F);

        sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 1));

        double angle = sp.getYRot() + 180.0D + (this.random.nextDouble() - 0.5D) * 60.0D;
        double rad = Math.toRadians(angle);
        double tx = sp.getX() - Math.sin(rad) * 30.0D;
        double tz = sp.getZ() + Math.cos(rad) * 30.0D;
        this.moveTo(tx, sp.getY(), tz, sp.getYRot(), 0);
        this.getNavigation().stop();
    }
}

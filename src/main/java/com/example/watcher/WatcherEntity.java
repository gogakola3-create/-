package com.example.watcher;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WatcherEntity extends Monster {

    public static final float ATTACK_DAMAGE = 6.0F;
    private static final double CHASE_SPEED = 0.45D;
    private static final double SEEN_DOT = 0.7D;

    private static final SoundEvent[] SCARY = {
            SoundEvents.AMBIENT_CAVE.value(), SoundEvents.ENDERMAN_STARE.value(), SoundEvents.GHAST_AMBIENT,
            SoundEvents.SOUL_ESCAPE.value(), SoundEvents.PHANTOM_AMBIENT.value(), SoundEvents.SKELETON_AMBIENT.value(),
            SoundEvents.WARDEN_AMBIENT.value()
    };

    private int ambientTimer = 0;
    private int nextAmbient = 120;
    private int attackCooldown = 0;
    private int digCooldown = 0;
    private int boatCheck = 0;
    private boolean scared = false;

    public WatcherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 9999.0D)
                .add(Attributes.MOVEMENT_SPEED, CHASE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean isInvulnerable() { return true; }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (attackCooldown > 0) attackCooldown--;
        if (digCooldown > 0) digCooldown--;

        ServerPlayer target = nearestServerPlayer(64.0D);
        if (target == null) {
            this.setNoGravity(false);
            this.noPhysics = false;
            return;
        }

        playAmbient(target);

        double dist = this.distanceTo(target);
        boolean seen = isLookedAtBy(target);

        if (dist > 8.0D) scared = false;

        if (seen && dist > 2.5D) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (!scared && dist < 4.0D) {
            scared = true;
            jumpscare(target);
            return;
        }

        this.noPhysics = true;
        this.setNoGravity(true);

        if (dist < 2.2D) {
            if (attackCooldown == 0) {
                target.hurt(this.damageSources().mobAttack(this), ATTACK_DAMAGE);
                target.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 1.5F, 0.6F);
                attackCooldown = 20;
            }
        } else {
            Vec3 goal = target.position().add(0, 1.0D, 0);
            Vec3 me = this.position().add(0, 1.0D, 0);
            Vec3 dir = goal.subtract(me).normalize();

            if (isBuried(target) && dist < 12.0D && digCooldown == 0) {
                digToward(dir);
                digCooldown = 3;
            }

            Vec3 step = dir.scale(CHASE_SPEED);
            this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.setYRot((float) (Math.toDegrees(Math.atan2(-dir.x, dir.z))));
        }

        if (boatCheck++ >= 10) {
            boatCheck = 0;
            breakNearbyBoats();
        }
    }

    private ServerPlayer nearestServerPlayer(double radius) {
        Player p = this.level().getNearestPlayer(this, radius);
        return p instanceof ServerPlayer sp ? sp : null;
    }

    private void playAmbient(ServerPlayer target) {
        ambientTimer++;
        if (ambientTimer >= nextAmbient) {
            ambientTimer = 0;
            nextAmbient = 80 + this.random.nextInt(160);
            SoundEvent s = SCARY[this.random.nextInt(SCARY.length)];
            float pitch = 0.4F + this.random.nextFloat() * 0.5F;
            target.playNotifySound(s, SoundSource.HOSTILE, 1.0F, pitch);
        }
    }

    private boolean isLookedAtBy(Player player) {
        Vec3 toWatcher = this.position().add(0, 1.6D, 0)
                .subtract(player.getEyePosition()).normalize();
        return player.getLookAngle().dot(toWatcher) > SEEN_DOT;
    }

    private boolean isBuried(ServerPlayer p) {
        BlockPos head = p.blockPosition().above();
        return isBlocking(head) && isBlocking(head.above());
    }

    private boolean isBlocking(BlockPos pos) {
        BlockState s = this.level().getBlockState(pos);
        return !s.isAir() && s.getDestroySpeed(this.level(), pos) >= 0.0F;
    }

    private void digToward(Vec3 dir) {
        int x = Mth.floor(this.getX() + dir.x * 1.2D);
        int y = Mth.floor(this.getY() + 1.0D + dir.y * 1.2D);
        int z = Mth.floor(this.getZ() + dir.z * 1.2D);
        for (BlockPos pos : new BlockPos[]{
                new BlockPos(x, y, z), new BlockPos(x, y + 1, z)}) {
            if (isBlocking(pos)) {
                this.level().destroyBlock(pos, true, this);
            }
        }
    }

    private void breakNearbyBoats() {
        AABB box = this.getBoundingBox().inflate(2.5D);
        List<Boat> boats = this.level().getEntitiesOfClass(Boat.class, box);
        for (Boat boat : boats) {
            boat.hurt(this.damageSources().mobAttack(this), 100.0F);
        }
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
        double tx = sp.getX() - Math.sin(rad) * 6.0D;
        double tz = sp.getZ() + Math.cos(rad) * 6.0D;
        this.moveTo(tx, sp.getY(), tz, sp.getYRot(), 0);
    }
}

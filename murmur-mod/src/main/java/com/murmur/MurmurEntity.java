package com.murmur;

import net.minecraft.block.BlockState;
import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.controller.FlyingMovementController;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.FlyingPathNavigator;
import net.minecraft.pathfinding.PathNavigator;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class MurmurEntity extends CreatureEntity {

    private static final DataParameter<Integer> STAGE =
            EntityDataManager.createKey(MurmurEntity.class, DataSerializers.VARINT);

    private long birthDay = -1L;
    private long ageDays = 0L;
    private int whisperTimer = 600;
    private int speakTimer = 2400;
    private int stareTimer = 100;

    public int attackCooldown = 0;
    public volatile boolean busy = false;
    public final List<String[]> history = new ArrayList<>();

    public MurmurEntity(EntityType<? extends MurmurEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
        this.moveController = new FlyingMovementController(this, 20, true);
        this.enablePersistence();
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MobEntity.func_233666_p_()
                .createMutableAttribute(Attributes.MAX_HEALTH, 40.0D)
                .createMutableAttribute(Attributes.FLYING_SPEED, 0.5D)
                .createMutableAttribute(Attributes.MOVEMENT_SPEED, 0.3D)
                .createMutableAttribute(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void registerData() {
        super.registerData();
        this.dataManager.register(STAGE, 0);
    }

    public int getStage() { return this.dataManager.get(STAGE); }
    private void setStage(int s) { this.dataManager.set(STAGE, s); }
    public long getAgeInDays() { return ageDays; }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new BehaviorGoal(this));
    }

    @Override
    protected PathNavigator createNavigator(World world) {
        FlyingPathNavigator nav = new FlyingPathNavigator(this, world);
        nav.setCanOpenDoors(false);
        nav.setCanSwim(true);
        nav.setCanEnterDoors(true);
        return nav;
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean onLivingFall(float distance, float multiplier) { return false; }

    @Override
    protected void updateFallState(double y, boolean onGround, BlockState state, BlockPos pos) { }

    /** Es invulnerable hasta que se quita la mascara. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (getStage() < 2 && !source.canHarmInCreative()) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (world.isRemote) return;

        long day = world.getDayTime() / 24000L;
        if (birthDay < 0) birthDay = day;
        ageDays = Math.max(0, day - birthDay);
        int s = ageDays >= Config.STAGE2_DAYS.get() ? 2 : (ageDays >= Config.STAGE1_DAYS.get() ? 1 : 0);
        if (s != getStage()) {
            setStage(s);
            onStageChange(s);
        }

        if (attackCooldown > 0) attackCooldown--;
        PlayerEntity p = world.getClosestPlayer(this, 48);
        if (p == null || p.isSpectator()) return;
        int stage = getStage();

        if (stage >= 1) {
            // susurros que vienen de ningun lado
            if (--whisperTimer <= 0) {
                whisperTimer = 400 + rand.nextInt(800);
                world.playSound(null, p.getPosX(), p.getPosY(), p.getPosZ(),
                        SoundEvents.AMBIENT_CAVE, SoundCategory.AMBIENT, 0.9F, 0.5F + rand.nextFloat() * 0.3F);
            }
            // habla sin que le hables
            if (--speakTimer <= 0) {
                speakTimer = 2400 + rand.nextInt(2400);
                MurmurChat.speak(this, p, "(el jugador no dijo nada. Deci algo por tu cuenta, algo que lo inquiete.)");
            }
        }
        if (stage >= 2 && --stareTimer <= 0) {
            stareTimer = 160;
            if (getDistanceSq(p) < 16 * 16) {
                p.addPotionEffect(new EffectInstance(Effects.BLINDNESS, 40, 0));
                world.playSound(null, p.getPosX(), p.getPosY(), p.getPosZ(),
                        SoundEvents.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1.0F, 0.6F);
            }
        }
    }

    private void onStageChange(int stage) {
        PlayerEntity p = world.getClosestPlayer(this, 64);
        if (p == null) return;
        if (stage == 1) {
            world.playSound(null, p.getPosX(), p.getPosY(), p.getPosZ(),
                    SoundEvents.AMBIENT_CAVE, SoundCategory.AMBIENT, 1.0F, 0.4F);
        } else if (stage == 2) {
            world.playSound(null, p.getPosX(), p.getPosY(), p.getPosZ(),
                    SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.HOSTILE, 1.0F, 0.5F);
            MurmurChat.send(this, "Ya no hace falta que finja.");
        }
    }

    @Override
    public void writeAdditional(CompoundNBT nbt) {
        super.writeAdditional(nbt);
        nbt.putLong("BirthDay", birthDay);
    }

    @Override
    public void readAdditional(CompoundNBT nbt) {
        super.readAdditional(nbt);
        if (nbt.contains("BirthDay")) birthDay = nbt.getLong("BirthDay");
    }

    // ---------------------------------------------------------------------------------------------
    static class BehaviorGoal extends Goal {
        private final MurmurEntity e;
        private PlayerEntity target;

        BehaviorGoal(MurmurEntity e) {
            this.e = e;
            this.setMutexFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean shouldExecute() {
            target = e.world.getClosestPlayer(e, 64);
            return target != null && !target.isSpectator();
        }

        @Override
        public boolean shouldContinueExecuting() { return shouldExecute(); }

        @Override
        public void tick() {
            int stage = e.getStage();
            double dSq = e.getDistanceSq(target);
            e.getLookController().setLookPositionWithEntity(target, 30.0F, 30.0F);
            Vector3d look = target.getLookVec();
            double bob = Math.sin(e.ticksExisted * 0.1D) * 0.15D;

            if (stage == 0) {
                // flota junto a tu hombro
                Vector3d side = new Vector3d(-look.z, 0, look.x).normalize();
                double tx = target.getPosX() + side.x * 1.3D;
                double ty = target.getPosYEye() + 0.2D + bob;
                double tz = target.getPosZ() + side.z * 1.3D;
                if (e.getDistanceSq(tx, ty, tz) > 1.0D)
                    e.getMoveHelper().setMoveTo(tx, ty, tz, dSq > 100 ? 1.8D : 1.0D);
            } else if (stage == 1) {
                // se queda detras tuyo, a unos pasos, siempre mirandote
                Vector3d flat = new Vector3d(look.x, 0, look.z).normalize();
                double tx = target.getPosX() - flat.x * 7.0D;
                double ty = target.getPosYEye() + 0.8D + bob;
                double tz = target.getPosZ() - flat.z * 7.0D;
                if (e.getDistanceSq(tx, ty, tz) > 4.0D)
                    e.getMoveHelper().setMoveTo(tx, ty, tz, 0.8D);
            } else {
                // te persigue
                e.getMoveHelper().setMoveTo(target.getPosX(), target.getPosYEye() - 0.3D, target.getPosZ(), 1.4D);
                if (dSq < 3.0D && e.attackCooldown <= 0) {
                    target.attackEntityFrom(DamageSource.causeMobDamage(e), 5.0F);
                    e.attackCooldown = 20;
                }
            }
        }
    }
}

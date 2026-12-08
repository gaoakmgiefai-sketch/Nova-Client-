package dev.nova.module;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class KillAura extends Feature {
    public static LivingEntity target;

    private final Setting range = add(Setting.num("Range", 3.1, 2.5, 3.5));
    private final Setting fov = add(Setting.num("FOV", 110.0, 30.0, 180.0));
    private final Setting yawSpeed = add(Setting.num("YawSpeed", 22.0, 8.0, 45.0));
    private final Setting pitchSpeed = add(Setting.num("PitchSpeed", 14.0, 5.0, 35.0));
    private final Setting players = add(Setting.flag("Players", true));
    private final Setting mobs = add(Setting.flag("Mobs", false));
    private final Setting rotate = add(Setting.flag("Rotate", true));
    private final Setting sprintReset = add(Setting.flag("SprintReset", true));
    private final Setting raycastOnly = add(Setting.flag("Raycast", true));

    private int attackCooldownTicks;
    private int sprintResetTicks;

    public KillAura() {
        super("KillAura", "Combat");
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            target = null;
            return;
        }
        if (mc.currentScreen != null || mc.player.isSpectator()) {
            target = null;
            return;
        }

        if (attackCooldownTicks > 0) {
            attackCooldownTicks--;
        }

        if (sprintResetTicks > 0) {
            mc.player.setSprinting(false);
            mc.options.sprintKey.setPressed(false);
            sprintResetTicks--;
            if (sprintResetTicks == 0 && mc.options.forwardKey.isPressed()) {
                mc.player.setSprinting(true);
            }
        }

        target = acquireTarget();
        if (target == null) {
            return;
        }

        if (rotate.on()) {
            Vec3d aimPoint = pickAimPoint(target);
            float[] desired = computeAngles(mc.player.getEyePos(), aimPoint);
            stepRotation(desired[0], desired[1]);
        }

        if (canAttack(target)) {
            executeAttack(target);
            attackCooldownTicks = ThreadLocalRandom.current().nextInt(1, 4);
        }
    }

    private LivingEntity acquireTarget() {
        Vec3d eyePos = mc.player.getEyePos();
        Box searchBox = mc.player.getBoundingBox().expand(range.value + 1.5);

        List<LivingEntity> candidates = mc.world.getEntitiesByClass(
                LivingEntity.class,
                searchBox,
                entity -> isValidTarget(entity, eyePos)
        );

        return candidates.stream()
                .min(Comparator
                        .comparingDouble((LivingEntity e) -> angleDelta(mc.player.getYaw(), mc.player.getPitch(), e, eyePos))
                        .thenComparingDouble(e -> e.squaredDistanceTo(mc.player)))
                .orElse(null);
    }

    private boolean isValidTarget(LivingEntity entity, Vec3d eyePos) {
        if (entity == mc.player || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (entity instanceof ArmorStandEntity) {
            return false;
        }
        boolean allowedType = (players.on() && entity instanceof PlayerEntity)
                || (mobs.on() && entity instanceof Monster);
        if (!allowedType) {
            return false;
        }
        if (entity instanceof PlayerEntity pe && pe.isCreative()) {
            return false;
        }
        if (closestBoxDistance(eyePos, entity.getBoundingBox()) > range.value) {
            return false;
        }
        return angleDelta(mc.player.getYaw(), mc.player.getPitch(), entity, eyePos) <= fov.value * 0.5;
    }

    private Vec3d pickAimPoint(LivingEntity t) {
        Box box = t.getBoundingBox();
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        double heightRatio = mc.player.isOnGround()
                ? rng.nextDouble(0.55, 0.88)
                : rng.nextDouble(0.35, 0.82);

        double x = MathHelper.lerp(rng.nextDouble(0.25, 0.75), box.minX, box.maxX);
        double y = MathHelper.lerp(heightRatio, box.minY, box.maxY);
        double z = MathHelper.lerp(rng.nextDouble(0.25, 0.75), box.minZ, box.maxZ);
        return new Vec3d(x, y, z);
    }

    private float[] computeAngles(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horizontalDist = Math.hypot(dx, dz);

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontalDist)));
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }

    private void stepRotation(float goalYaw, float goalPitch) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        float yawDiff = MathHelper.wrapDegrees(goalYaw - mc.player.getYaw());
        float pitchDiff = MathHelper.clamp(goalPitch - mc.player.getPitch(), -90.0f, 90.0f);

        float maxY = (float) yawSpeed.value;
        float minY = Math.max(4.0f, maxY * 0.55f);
        float maxP = (float) pitchSpeed.value;
        float minP = Math.max(3.0f, maxP * 0.55f);

        float yawStepSpeed = rng.nextFloat() * (maxY - minY) + minY;
        float pitchStepSpeed = rng.nextFloat() * (maxP - minP) + minP;

        float yawFactor = MathHelper.clamp(Math.abs(yawDiff) / 25.0f, 0.25f, 1.0f);
        float pitchFactor = MathHelper.clamp(Math.abs(pitchDiff) / 20.0f, 0.25f, 1.0f);

        float deltaYaw = MathHelper.clamp(yawDiff, -yawStepSpeed * yawFactor, yawStepSpeed * yawFactor);
        float deltaPitch = MathHelper.clamp(pitchDiff, -pitchStepSpeed * pitchFactor, pitchStepSpeed * pitchFactor);

        float jitterYaw = (rng.nextFloat() - 0.5f) * 0.45f;
        float jitterPitch = (rng.nextFloat() - 0.5f) * 0.35f;

        mc.player.setYaw(mc.player.getYaw() + deltaYaw + jitterYaw);
        mc.player.setPitch(MathHelper.clamp(mc.player.getPitch() + deltaPitch + jitterPitch, -90.0f, 90.0f));
    }

    private boolean canAttack(LivingEntity t) {
        if (attackCooldownTicks > 0) {
            return false;
        }
        if (mc.player.getAttackCooldownProgress(0.5f) < 0.92f) {
            return false;
        }
        Box box = t.getBoundingBox();
        Vec3d eyePos = mc.player.getEyePos();
        if (closestBoxDistance(eyePos, box) > range.value) {
            return false;
        }
        if (raycastOnly.on()) {
            Vec3d lookEnd = eyePos.add(mc.player.getRotationVec(1.0f).multiply(range.value + 0.15));
            return box.raycast(eyePos, lookEnd).isPresent();
        }
        return true;
    }

    private void executeAttack(LivingEntity t) {
        if (sprintReset.on() && mc.player.isSprinting()) {
            sprintResetTicks = 2;
            mc.player.setSprinting(false);
            mc.options.sprintKey.setPressed(false);
        }
        mc.interactionManager.attackEntity(mc.player, t);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private double angleDelta(float currentYaw, float currentPitch, LivingEntity t, Vec3d eyePos) {
        float[] targetAngles = computeAngles(eyePos, t.getBoundingBox().getCenter());
        float dYaw = MathHelper.wrapDegrees(targetAngles[0] - currentYaw);
        float dPitch = targetAngles[1] - currentPitch;
        return Math.hypot(dYaw, dPitch);
    }

    private double closestBoxDistance(Vec3d point, Box box) {
        double cx = MathHelper.clamp(point.x, box.minX, box.maxX);
        double cy = MathHelper.clamp(point.y, box.minY, box.maxY);
        double cz = MathHelper.clamp(point.z, box.minZ, box.maxZ);
        return Math.sqrt(point.squaredDistanceTo(cx, cy, cz));
    }

    @Override
    public void onDisable() {
        target = null;
        attackCooldownTicks = 0;
        sprintResetTicks = 0;
    }
}

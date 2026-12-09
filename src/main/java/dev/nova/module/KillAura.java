// language: Java, file: KillAura.java, target: Fabric 1.21.11 (Nova mod)
package dev.nova.module;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class KillAura extends Feature {
    public static LivingEntity target;

    private static final float SMOOTHBACK_DONE_DEGREES = 1.0f;
    private static final long SMOOTHBACK_MAX_MS = 1500L;
    private static final float PITCH_BASE_SPEED = 7.0f;
    private static final float PITCH_APPROACH = 0.35f;

    private final Setting range = add(Setting.num("Range", 3.1, 2.5, 3.5));
    private final Setting fov = add(Setting.num("FOV", 110.0, 30.0, 180.0));
    private final Setting players = add(Setting.flag("Players", true));
    private final Setting mobs = add(Setting.flag("Mobs", false));
    private final Setting rotate = add(Setting.flag("Rotate", true));
    private final Setting sprintReset = add(Setting.flag("SprintReset", true));
    private final Setting raycastOnly = add(Setting.flag("Raycast", true));

    private float slowYawTicks = 1.0f;
    private float slowPitchTicks = 1.0f;
    private float heldPitch;
    private boolean pitchHeld;
    private int heldTargetId = -1;
    private float yawVelocity;
    private float pitchVelocity;

    private boolean hadTarget;
    private boolean smoothbackActive;
    private long smoothbackStartMs = -1L;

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

        if (target != null) {
            hadTarget = true;
            smoothbackActive = false;
            smoothbackStartMs = -1L;

            if (heldTargetId != target.getId()) {
                heldTargetId = target.getId();
                pitchHeld = false;
                yawVelocity = 0.0f;
                pitchVelocity = 0.0f;
            }

            if (rotate.on()) {
                applySpookyRotation(target);
            }

            if (canAttack(target)) {
                executeAttack(target);
                attackCooldownTicks = ThreadLocalRandom.current().nextInt(1, 4);
            }
            return;
        }

        if (hadTarget) {
            hadTarget = false;
            smoothbackActive = true;
            smoothbackStartMs = System.currentTimeMillis();
            pitchHeld = false;
            heldTargetId = -1;
            yawVelocity = 0.0f;
            pitchVelocity = 0.0f;
        }

        if (smoothbackActive && rotate.on()) {
            stepSmoothback();
        }
    }

    private void applySpookyRotation(LivingEntity t) {
        float curYaw = mc.player.getYaw();
        float curPitch = mc.player.getPitch();
        float maxRange = (float) range.value;
        Box box = t.getBoundingBox();

        if (aimsAtBox(curYaw, curPitch, maxRange, box)) {
            heldPitch = curPitch;
            pitchHeld = true;
            yawVelocity = MathHelper.lerp(0.4f, yawVelocity, 0.0f);
            pitchVelocity = MathHelper.lerp(0.4f, pitchVelocity, 0.0f);
            return;
        }

        Vec3d eye = mc.player.getEyePos();
        Vec3d aimPoint = pickAimPoint(t);
        float[] targetAngles = computeAngles(eye, aimPoint);

        float yawDelta = MathHelper.wrapDegrees(targetAngles[0] - curYaw);
        float pitchDelta = MathHelper.clamp(targetAngles[1] - curPitch, -89.5f, 89.5f);

        float distToTarget = (float) mc.player.getPos().distanceTo(t.getPos());
        float distFactor = MathHelper.clamp(0.3f + 0.7f * (distToTarget / Math.max(maxRange, 0.1f)), 0.0f, 1.0f);
        boolean hasTrace = hasLineOfSight(eye, box.getCenter());

        if (hasTrace) {
            slowYawTicks = MathHelper.lerp(0.35f, slowYawTicks, 0.7f);
            slowPitchTicks = MathHelper.lerp(0.35f, slowPitchTicks, 0.5f);
        } else {
            slowYawTicks = MathHelper.lerp(0.35f, slowYawTicks, 1.0f);
            slowPitchTicks = MathHelper.lerp(0.35f, slowPitchTicks, 1.0f);
        }

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        float speedFactor = rng.nextFloat() * 0.2f + 0.55f;
        float yawSpeed = (rng.nextFloat() * 6.0f + 26.0f) * slowYawTicks;
        float pitchSpeed = (rng.nextFloat() * 4.0f + 8.0f) * slowPitchTicks;

        long now = System.currentTimeMillis();
        yawDelta += (float) (Math.cos(now / 50.0) * (2.8f * distFactor));
        pitchDelta += (float) (Math.sin(now / 60.0) * (4.2f * distFactor));

        float nextYawRaw = curYaw + MathHelper.clamp(yawDelta, -yawSpeed, yawSpeed) * speedFactor;
        float rateFactor = MathHelper.clamp(3.5f / Math.max(distToTarget, 0.75f), 0.4f, 2.2f);
        float response = MathHelper.clamp(0.22f + 0.28f * rateFactor, 0.25f, 0.85f);

        float yawStep = MathHelper.wrapDegrees(nextYawRaw - curYaw);
        yawVelocity = MathHelper.lerp(response, yawVelocity, yawStep);
        float newYaw = curYaw + yawVelocity;

        float frozenPitch = pitchHeld ? heldPitch : curPitch;
        if (aimsAtBox(newYaw, frozenPitch, maxRange, box)) {
            heldPitch = frozenPitch;
            pitchHeld = true;
            pitchVelocity = MathHelper.lerp(0.4f, pitchVelocity, 0.0f);
            mc.player.setYaw(newYaw);
            mc.player.setPitch(frozenPitch);
            return;
        }

        float remainingPitch = MathHelper.wrapDegrees(targetAngles[1] - curPitch);
        float maxPitchStep = PITCH_BASE_SPEED * rateFactor;
        float desiredPitchStep = MathHelper.clamp(remainingPitch * PITCH_APPROACH, -maxPitchStep, maxPitchStep);

        pitchVelocity = MathHelper.lerp(response, pitchVelocity, desiredPitchStep);
        float newPitch = MathHelper.clamp(curPitch + pitchVelocity, -89.5f, 89.5f);

        heldPitch = newPitch;
        pitchHeld = true;

        mc.player.setYaw(newYaw);
        mc.player.setPitch(newPitch);
    }

    private void stepSmoothback() {
        float curYaw = mc.player.getYaw();
        float curPitch = mc.player.getPitch();
        float dYaw = MathHelper.wrapDegrees(curYaw - curYaw);
        float dPitch = 0.0f;

        boolean timedOut = System.currentTimeMillis() - smoothbackStartMs > SMOOTHBACK_MAX_MS;
        float diff = (float) Math.hypot(dYaw, dPitch);
        if (diff <= SMOOTHBACK_DONE_DEGREES || timedOut) {
            smoothbackActive = false;
            smoothbackStartMs = -1L;
            return;
        }

        float step = 35.0f;
        mc.player.setYaw(curYaw + MathHelper.clamp(dYaw, -step, step));
        mc.player.setPitch(MathHelper.clamp(curPitch + MathHelper.clamp(dPitch, -step, step), -89.5f, 89.5f));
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
        double h = mc.player.isOnGround() ? rng.nextDouble(0.55, 0.88) : rng.nextDouble(0.35, 0.82);
        double x = MathHelper.lerp(rng.nextDouble(0.25, 0.75), box.minX, box.maxX);
        double y = MathHelper.lerp(h, box.minY, box.maxY);
        double z = MathHelper.lerp(rng.nextDouble(0.25, 0.75), box.minZ, box.maxZ);
        return new Vec3d(x, y, z);
    }

    private float[] computeAngles(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horiz = Math.hypot(dx, dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[]{yaw, MathHelper.clamp(pitch, -90.0f, 90.0f)};
    }

    private boolean aimsAtBox(float yaw, float pitch, float maxRange, Box box) {
        Vec3d eye = mc.player.getEyePos();
        Vec3d dir = Vec3d.fromPolar(pitch, yaw).normalize().multiply(maxRange);
        return box.raycast(eye, eye.add(dir)).isPresent();
    }

    private boolean hasLineOfSight(Vec3d from, Vec3d to) {
        HitResult hit = mc.world.raycast(new RaycastContext(
                from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player
        ));
        return hit.getType() == HitResult.Type.MISS;
    }

    private boolean canAttack(LivingEntity t) {
        if (attackCooldownTicks > 0 || mc.player.getAttackCooldownProgress(0.5f) < 0.92f) {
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

    private double angleDelta(float curYaw, float curPitch, LivingEntity t, Vec3d eyePos) {
        float[] a = computeAngles(eyePos, t.getBoundingBox().getCenter());
        float dYaw = MathHelper.wrapDegrees(a[0] - curYaw);
        float dPitch = a[1] - curPitch;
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
        pitchHeld = false;
        heldTargetId = -1;
        yawVelocity = 0.0f;
        pitchVelocity = 0.0f;
        smoothbackActive = false;
    }
}

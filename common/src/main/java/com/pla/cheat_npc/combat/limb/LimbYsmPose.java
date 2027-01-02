package com.pla.cheat_npc.combat.limb;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.client.compat.YsmBoneLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pla.smart_npc.compat.YesSteveModelCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Transfers Limb by Limb's vanilla-model pose to YSM's humanoid bones for one draw. */
public final class LimbYsmPose implements AutoCloseable {
    private static final Map<Object, Rig> RIGS = new WeakHashMap<>();
    private static PlayerModel<AbstractClientPlayer> sampler;
    private static Bindings bindings;
    private static LimbYsmPose current;
    private static boolean failed;
    private final LimbYsmPose previous = current;
    private final Map<float[], float[]> saved = new IdentityHashMap<>();
    private final Map<Joint, Rotation> rotations;
    private final boolean posed;
    private final boolean firstPerson;
    private final Arm rightArm, leftArm;
    private final float yawCorrection;
    private final boolean playerCrawl;
    final Vec3 offset;
    final float yaw;
    final Matrix4f tilt;
    final float heldWeight;

    private LimbYsmPose(Map<Joint, Rotation> rotations, boolean posed, boolean firstPerson, Arm rightArm, Arm leftArm,
                        float yawCorrection, boolean playerCrawl, Vec3 offset, float yaw, Matrix4f tilt, float heldWeight) {
        this.rotations = rotations;
        this.posed = posed;
        this.firstPerson = firstPerson;
        this.rightArm = rightArm;
        this.leftArm = leftArm;
        this.yawCorrection = yawCorrection;
        this.playerCrawl = playerCrawl;
        this.offset = offset;
        this.yaw = yaw;
        this.tilt = tilt;
        this.heldWeight = heldWeight;
        current = this;
    }

    public static boolean drawFirstPersonArmsOnly() {
        return current != null && current.firstPerson;
    }

    public static boolean active() {
        return current != null;
    }

    public Arm arm(boolean right) {
        return right ? rightArm : leftArm;
    }

    public static PoseStack.Pose alignPlayer(PoseStack.Pose source) {
        if (current == null || LimbYsmPieces.building() || !current.playerCrawl && Math.abs(current.yawCorrection) < 0.001F) return source;
        PoseStack.Pose adjusted = new PoseStack().last();
        adjusted.pose().set(source.pose()).rotateY(current.yawCorrection);
        adjusted.normal().set(source.normal()).rotateY(current.yawCorrection);
        if (current.playerCrawl) {
            adjusted.pose().mul(current.tilt);
            adjusted.normal().rotateX(-Mth.HALF_PI);
        }
        return adjusted;
    }

    public static boolean available() {
        return !failed && LimbByLimbPower.isSupported() && YesSteveModelCompat.isSupported();
    }

    public static LimbYsmPose sample(AbstractClientPlayer player, float partialTick) {
        return sample(player, player, partialTick);
    }

    public static LimbYsmPose sample(AbstractClientPlayer player, LivingEntity source, float partialTick) {
        if (!available()) return null;
        try {
            if (bindings == null) bindings = new Bindings();
            if (sampler == null) sampler = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            return bindings.sample(player, source, partialTick);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed = true;
            CheatNpc.LOGGER.warn("Could not sample Limb by Limb poses for YSM", error);
            return null;
        }
    }

    public static void apply(Object definition, float[] transforms) {
        if (current == null || failed) return;
        try {
            var rig = RIGS.get(definition);
            if (rig == null) {
                List<?> bones = YsmBoneLayout.bones(definition);
                if (bones.isEmpty()) return;
                List<String> names = YsmBoneLayout.names(bones);
                var joints = new EnumMap<Joint, Integer>(Joint.class);
                for (Joint joint : Joint.values()) {
                    for (String alias : joint.aliases) {
                        int index = names.indexOf(alias);
                        if (index < 0) continue;
                        joints.put(joint, index * YsmBoneLayout.STRIDE);
                        break;
                    }
                }
                List<RestLink> links = new ArrayList<>();
                Method[] axes = YsmBoneLayout.restRotationMethods(bones.get(0).getClass());
                for (String name : List.of("root", "mallbody", "allbody", "body", "mupbody", "upbody", "mupperbody", "upperbody",
                        "arm", "leftshoulder", "rightshoulder", "lefthand", "righthand", "leftwrist", "rightwrist", "mhead", "head")) {
                    int index = names.indexOf(name);
                    int slot = index * YsmBoneLayout.STRIDE;
                    if (index >= 0 && !joints.containsValue(slot)) links.add(new RestLink(slot, YsmBoneLayout.restRotation(bones.get(index), axes)));
                }
                rig = new Rig(joints, links);
                RIGS.put(definition, rig);
            }
            if (!rig.joints.isEmpty()) current.apply(rig, transforms);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed = true;
            CheatNpc.LOGGER.warn("Could not retarget Limb by Limb poses to YSM", error);
        }
    }

    private void apply(Rig rig, float[] transforms) {
        float[] original = saved.computeIfAbsent(transforms, float[]::clone);
        if (posed) {
            for (RestLink link : rig.links) {
                int slot = link.slot;
                if (slot + 5 >= transforms.length) continue;
                transforms[slot] = link.angles.x;
                transforms[slot + 1] = link.angles.y;
                transforms[slot + 2] = link.angles.z;
                transforms[slot + 3] = transforms[slot + 4] = transforms[slot + 5] = 0;
            }
        }
        for (var entry : rig.joints.entrySet()) {
            Rotation rotation = rotations.get(entry.getKey());
            int slot = entry.getValue();
            if (slot + 10 >= transforms.length || rotation == null) continue;
            if (posed) {
                // Convert from vanilla model space (left and down are positive) to YSM's upright space.
                Vector3f angles = rotation.ysmAngles();
                if (entry.getKey() == Joint.RIGHT_ARM && !rig.joints.containsKey(Joint.RIGHT_FOREARM) && rightArm != null) angles = rightArm.ysmAngles;
                if (entry.getKey() == Joint.LEFT_ARM && !rig.joints.containsKey(Joint.LEFT_FOREARM) && leftArm != null) angles = leftArm.ysmAngles;
                transforms[slot] = angles.x;
                transforms[slot + 1] = angles.y;
                transforms[slot + 2] = angles.z;
                transforms[slot + 3] = -rotation.dx;
                transforms[slot + 4] = -rotation.dy;
                transforms[slot + 5] = rotation.dz;
                Arm arm = entry.getKey() == Joint.RIGHT_ARM ? rightArm : entry.getKey() == Joint.LEFT_ARM ? leftArm : null;
                if (arm != null) {
                    Joint elbow = entry.getKey() == Joint.RIGHT_ARM ? Joint.RIGHT_FOREARM : Joint.LEFT_FOREARM;
                    Joint wrist = entry.getKey() == Joint.RIGHT_ARM ? Joint.RIGHT_HAND : Joint.LEFT_HAND;
                    Integer hand = rig.joints.get(wrist);
                    if (hand != null && hand + 7 < transforms.length) {
                        float reach = Mth.clamp(rig.joints.containsKey(elbow) ? arm.scale : arm.straightScale, 0.5F, 6);
                        transforms[slot + 7] = original[slot + 7] * reach;
                        // Inherit the relocated wrist, but undo the parent's length scale on the hand.
                        transforms[hand + 7] = original[hand + 7] / reach;
                    }
                }
            }
            if (rotation.hidden) {
                transforms[slot + 6] = 0;
                transforms[slot + 7] = 0;
                transforms[slot + 8] = 0;
                transforms[slot + 9] = 1;
                transforms[slot + 10] = 1;
            }
        }
    }

    private record Rig(Map<Joint, Integer> joints, List<RestLink> links) {}

    private record RestLink(int slot, Vector3f angles) {}

    @Override
    public void close() {
        saved.forEach((transforms, original) -> System.arraycopy(original, 0, transforms, 0, original.length));
        current = previous;
    }

    private enum Joint {
        HEAD("allhead", "head", "mhead"), TORSO("upbody", "upperbody", "body"),
        RIGHT_ARM("allrightarm", "rightarm", "armright", "rightupperarm"), LEFT_ARM("allleftarm", "leftarm", "armleft", "leftupperarm"),
        RIGHT_LEG("allrightleg", "rightleg", "rightthigh", "legright"), LEFT_LEG("allleftleg", "leftleg", "leftthigh", "legleft"),
        RIGHT_FOREARM("rightforearm", "rightelbow", "forearmright", "rightlowerarm"),
        LEFT_FOREARM("leftforearm", "leftelbow", "forearmleft", "leftlowerarm"),
        RIGHT_HAND("righthand", "rightwrist", "handright", "wristright"),
        LEFT_HAND("lefthand", "leftwrist", "handleft", "wristleft"),
        RIGHT_SHIN("rightlowerleg", "rightknee", "rightshin"), LEFT_SHIN("leftlowerleg", "leftknee", "leftshin");

        final String[] aliases;

        Joint(String... aliases) {
            this.aliases = aliases;
        }
    }

    private record Rotation(float x, float y, float z, float dx, float dy, float dz, boolean hidden) {
        static Rotation part(ModelPart part, boolean present) {
            var base = part.getInitialPose();
            return new Rotation(part.xRot, part.yRot, part.zRot, part.x - base.x, part.y - base.y, part.z - base.z, !present);
        }

        static Rotation bend(float angle) {
            return new Rotation(angle, 0, 0, 0, 0, 0, false);
        }

        Vector3f ysmAngles() {
            return new Vector3f(-x, -y, z);
        }
    }

    public record Arm(Vec3 shoulder, Vec3 hand, float bodyYaw, Vector3f ysmAngles, float scale, float straightScale) {}

    private static final class Bindings {
        private final Method begin, end, limbs, restore, extractGrab, extractLimbs, yawTilt, bend, heldWeight;
        private final Method body, isCorpse, placeBody, turnBody, inLevel, prepareFirstPerson;
        private final Method limbFrame, toWorld, frameYaw, weight, lengthScale, isPresent, jointY, endY;
        private final Field x, y, z, bodyRot, netHeadYaw;
        private final Object rightArm, leftArm, rightLeg, leftLeg, head;

        Bindings() throws ReflectiveOperationException {
            Class<?> frame = type("client.render.mc1.EntityFrame");
            Class<?> grabPose = type("client.grab.mc1.GrabPose");
            Class<?> limb = type("limb.Limb");
            Class<?> pose = type("client.pose.LimbPose");
            Class<?> drawn = type("client.corpse.DrawnBody");
            begin = frame.getMethod("begin", LivingEntity.class, float.class);
            end = frame.getMethod("end");
            limbs = frame.getMethod("limbs");
            restore = grabPose.getMethod("restore", frame);
            extractGrab = grabPose.getMethod("extract", LivingEntity.class, frame);
            extractLimbs = type("client.pose.mc1.LimbPoses").getMethod("extract", AbstractClientPlayer.class, frame, boolean.class);
            yawTilt = grabPose.getMethod("tilt", frame, PoseStack.class);
            heldWeight = grabPose.getMethod("heldWeight", frame);
            bend = pose.getMethod("drawnBend", limb);
            jointY = limb.getMethod("jointY");
            endY = limb.getMethod("endY");
            weight = pose.getMethod("weight", limb);
            lengthScale = pose.getMethod("drawnLengthScale", limb);
            limbFrame = pose.getMethod("frame");
            toWorld = type("limb.BodyFrame").getMethod("toWorld", Vector3fc.class);
            frameYaw = type("limb.BodyFrame").getMethod("bodyYaw");
            isPresent = type("client.limb.LimbPresence").getMethod("isPresent", Entity.class, limb);
            body = frame.getMethod("body");
            isCorpse = drawn.getMethod("isCorpse");
            placeBody = frame.getMethod("placeBody");
            turnBody = drawn.getMethod("turn", PoseStack.class, Runnable.class);
            inLevel = frame.getMethod("inLevel");
            prepareFirstPerson = type("client.body.mc1.FirstPersonBody").getMethod("prepare", LocalPlayer.class, frame, Camera.class);
            x = frame.getField("x");
            y = frame.getField("y");
            z = frame.getField("z");
            bodyRot = frame.getField("bodyRot");
            netHeadYaw = frame.getField("netHeadYaw");
            rightArm = limb.getField("RIGHT_ARM").get(null);
            leftArm = limb.getField("LEFT_ARM").get(null);
            rightLeg = limb.getField("RIGHT_LEG").get(null);
            leftLeg = limb.getField("LEFT_LEG").get(null);
            head = limb.getField("HEAD").get(null);
        }

        LimbYsmPose sample(AbstractClientPlayer actor, LivingEntity source, float partial) throws ReflectiveOperationException {
            Object frame = begin.invoke(null, actor, partial);
            try {
                float originalYaw = bodyRot.getFloat(frame);
                Object drawn = body.invoke(frame);
                boolean levelPass = (boolean) inLevel.invoke(frame);
                // A HUD or inventory preview must never create a second pair of world halves.
                if (!levelPass && LimbClientActor.isSplitting(actor)) return null;
                boolean corpse = (boolean) isCorpse.invoke(drawn);
                var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
                boolean firstPerson = levelPass && actor == Minecraft.getInstance().player && camera.getEntity() == actor
                        && !camera.isDetached() && LimbClientActor.isGrabbing(actor) && LimbYsmPlayers.renders(actor);
                List.of(sampler.head, sampler.body, sampler.rightArm, sampler.leftArm, sampler.rightLeg, sampler.leftLeg).forEach(part -> {
                    part.resetPose();
                    part.visible = true;
                    part.xScale = part.yScale = part.zScale = 1;
                });
                extractGrab.invoke(null, actor, frame);
                extractLimbs.invoke(null, actor, frame, firstPerson);
                if (firstPerson) prepareFirstPerson.invoke(null, actor, frame, camera);
                placeBody.invoke(frame);
                boolean crawling = levelPass && !corpse && LimbClientActor.isCrawling(actor);
                sampler.swimAmount = crawling ? actor.getSwimAmount(partial) : 0.0F;
                sampler.setupAnim(actor, actor.walkAnimation.position(partial), actor.walkAnimation.speed(partial),
                        actor.tickCount + partial, netHeadYaw.getFloat(frame), actor.getViewXRot(partial));
                // Keep the face clear of the floor on rigs with a low neck pivot.
                if (crawling) sampler.head.xRot = Mth.lerp(sampler.swimAmount, sampler.head.xRot, -75.0F * Mth.DEG_TO_RAD);
                Object limbPose = limbs.invoke(frame);
                var parts = new EnumMap<Joint, Rotation>(Joint.class);
                parts.put(Joint.HEAD, part(source, head, sampler.head));
                parts.put(Joint.TORSO, Rotation.part(sampler.body, true));
                parts.put(Joint.RIGHT_ARM, part(source, rightArm, sampler.rightArm));
                parts.put(Joint.LEFT_ARM, part(source, leftArm, sampler.leftArm));
                parts.put(Joint.RIGHT_LEG, part(source, rightLeg, sampler.rightLeg));
                parts.put(Joint.LEFT_LEG, part(source, leftLeg, sampler.leftLeg));
                parts.put(Joint.RIGHT_FOREARM, Rotation.bend((float) bend.invoke(limbPose, rightArm)));
                parts.put(Joint.LEFT_FOREARM, Rotation.bend((float) bend.invoke(limbPose, leftArm)));
                parts.put(Joint.RIGHT_SHIN, Rotation.bend((float) bend.invoke(limbPose, rightLeg)));
                parts.put(Joint.LEFT_SHIN, Rotation.bend((float) bend.invoke(limbPose, leftLeg)));
                var offset = new Vec3(x.getDouble(frame), y.getDouble(frame), z.getDouble(frame)).subtract(actor.getPosition(partial));
                PoseStack tilt = new PoseStack();
                float yaw = bodyRot.getFloat(frame);
                if (crawling) {
                    // YSM bypasses PlayerRenderer.setupRotations. Compensate for
                    // Limb by Limb's vanilla body drop to keep YSM shoulders above ground.
                    tilt.mulPose(Axis.XP.rotationDegrees(-90.0F));
                    tilt.translate(0.0F, -1.0F, 0.3F - (float) offset.y);
                } else if (corpse) {
                    tilt.mulPose(Axis.YP.rotationDegrees(yaw - 180));
                    turnBody.invoke(drawn, tilt, (Runnable) () -> {});
                } else {
                    yawTilt.invoke(null, frame, tilt);
                }
                boolean grabbed = LimbClientActor.hasGrab(actor);
                float correction = grabbed && !LimbClientActor.isDisplay(actor) ? Mth.wrapDegrees(originalYaw - yaw) * Mth.DEG_TO_RAD : 0;
                Arm right = arm(source, rightArm, limbPose, sampler.rightArm);
                Arm left = arm(source, leftArm, limbPose, sampler.leftArm);
                float liftBlend = corpse ? 0 : (float) heldWeight.invoke(null, frame);
                return new LimbYsmPose(parts, grabbed || corpse || crawling, firstPerson, right, left, correction, crawling && !LimbClientActor.isDisplay(actor), offset, yaw, new Matrix4f(tilt.last().pose()), liftBlend);
            } finally {
                try {
                    restore.invoke(null, frame);
                } finally {
                    end.invoke(null);
                }
            }
        }

        private Rotation part(Entity source, Object limb, ModelPart model) throws ReflectiveOperationException {
            return Rotation.part(model, (boolean) isPresent.invoke(null, source, limb));
        }

        private Arm arm(Entity source, Object limb, Object nativePose, ModelPart model) throws ReflectiveOperationException {
            if ((float) weight.invoke(nativePose, limb) <= 0 || !(boolean) isPresent.invoke(null, source, limb)) return null;
            float scale = (float) lengthScale.invoke(nativePose, limb);
            float end = (float) endY.invoke(limb);
            float upper = (float) jointY.invoke(limb) * scale;
            float lower = end * scale - upper;
            float elbow = (float) bend.invoke(nativePose, limb);
            var localReach = new Vector3f(0, upper + lower * Mth.cos(elbow), lower * Mth.sin(elbow));
            var shoulderTurn = new Quaternionf().rotationZYX(model.zRot, model.yRot, model.xRot);
            var pivot = new Vector3f(model.x, model.y, model.z);
            var endpoint = shoulderTurn.transform(new Vector3f(localReach)).add(pivot);
            if (localReach.lengthSquared() > 1.0E-4F) shoulderTurn.rotateTo(0, 1, 0, localReach.x, localReach.y, localReach.z);
            Vector3f angles = shoulderTurn.getEulerAnglesZYX(new Vector3f()).mul(-1, -1, 1);
            Object bodyFrame = limbFrame.invoke(nativePose);
            return new Arm((Vec3) toWorld.invoke(bodyFrame, pivot), (Vec3) toWorld.invoke(bodyFrame, endpoint),
                    (float) frameYaw.invoke(bodyFrame), angles, scale, Math.max(0.5F, localReach.length() / end));
        }

        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName("fr.limbbylimb." + name);
        }
    }
}

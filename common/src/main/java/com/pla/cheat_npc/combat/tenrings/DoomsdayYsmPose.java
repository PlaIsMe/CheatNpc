package com.pla.cheat_npc.combat.tenrings;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.tenrings.DoomsdayClientCast.Joint;
import dev.architectury.platform.Platform;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/** Applies Doomsday's joint rotations only while Smart NPC draws a casting YSM model. */
public final class DoomsdayYsmPose implements AutoCloseable {
    private static final int BONE_STRIDE = 12;
    private static final Vector3f NEUTRAL_ROTATION = new Vector3f();
    private static final Map<Object, List<Bone>> RIGS = new WeakHashMap<>();
    private static DoomsdayYsmPose current;
    private static boolean failed;

    private final DoomsdayYsmPose previous = current;
    private final Map<float[], float[]> saved = new IdentityHashMap<>();
    private final Map<Joint, Vector3f> angles = new EnumMap<>(Joint.class);
    private final Vector3f hips;

    DoomsdayYsmPose(Map<Joint, Matrix4f> pose) {
        for (var entry : pose.entrySet()) {
            Joint joint = entry.getKey();
            Matrix4f local = joint.parent == null ? entry.getValue() : new Matrix4f(pose.get(joint.parent)).invert().mul(entry.getValue());
            angles.put(joint, rotation(joint, local));
        }
        hips = pose.get(Joint.TORSO).transformPosition(new Vector3f(0, -.75f, 0));
        current = this;
    }

    private static Vector3f rotation(Joint joint, Matrix4f local) {
        return switch (joint) {
            // Form authors the shoulder as yaw then pitch, and the elbow as pitch only.
            // Keep those axes through the vertical poses instead of decomposing a full Euler rotation.
            case RIGHT_ARM, LEFT_ARM -> new Vector3f((float) Math.atan2(-local.m21(), local.m11()),
                    (float) Math.atan2(-local.m02(), local.m00()), 0);
            case RIGHT_FOREARM, LEFT_FOREARM -> new Vector3f((float) Math.atan2(-local.m21(), local.m11()), 0, 0);
            default -> local.getEulerAnglesZYX(new Vector3f());
        };
    }

    public static void apply(Object definition, float[] transforms) {
        if (current == null) return;
        if (failed) return;
        try {
            List<Bone> rig = RIGS.get(definition);
            if (rig == null) {
                rig = rig(definition);
                RIGS.put(definition, rig);
            }
            if (!rig.isEmpty()) current.apply(rig, transforms);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed = true;
            CheatNpc.LOGGER.warn("Could not retarget Doomsday poses to YSM; keeping YSM's animation", error);
        }
    }

    private void apply(List<Bone> rig, float[] transforms) {
        saved.computeIfAbsent(transforms, float[]::clone);
        for (Bone bone : rig) {
            int slot = bone.slot;
            if (slot + 8 >= transforms.length) continue;
            Vector3f rotation = bone.joint == null ? bone.rest : angles.get(bone.joint);
            transforms[slot] = rotation.x;
            transforms[slot + 1] = rotation.y;
            transforms[slot + 2] = rotation.z;
            boolean torso = bone.joint == Joint.TORSO;
            transforms[slot + 3] = torso ? -16 * hips.x : 0;
            transforms[slot + 4] = torso ? 16 * (hips.y - .741f) : 0;
            transforms[slot + 5] = torso ? 16 * (hips.z - .04f) : 0;
            transforms[slot + 6] = 1;
            transforms[slot + 7] = 1;
            transforms[slot + 8] = 1;
        }
    }

    private static List<Bone> rig(Object definition) throws ReflectiveOperationException {
        String methodName = Platform.isFabric() ? "OoOo0OooO0OOO0Oo00000o00" : "Oo0Oo0o00O00Oo0OOoOOoooo";
        List<?> bones = (List<?>) definition.getClass().getMethod(methodName).invoke(definition);
        List<String> names = new ArrayList<>(bones.size());
        if (bones.isEmpty()) return List.of();
        Method name = bones.get(0).getClass().getMethod(methodName);
        for (Object bone : bones) {
            names.add(((String) name.invoke(bone)).toLowerCase(Locale.ROOT).replace("_", ""));
        }
        List<Bone> joints = new ArrayList<>();
        add(joints, names, Joint.TORSO, "allbody", "body", "root", "upbody");
        add(joints, names, Joint.HEAD, "allhead", "head");
        add(joints, names, Joint.RIGHT_ARM, "rightarm", "armright");
        add(joints, names, Joint.RIGHT_FOREARM, "rightforearm", "rightelbow", "forearmright", "righthand");
        add(joints, names, Joint.LEFT_ARM, "leftarm", "armleft");
        add(joints, names, Joint.LEFT_FOREARM, "leftforearm", "leftelbow", "forearmleft", "lefthand");
        add(joints, names, Joint.RIGHT_LEG, "rightleg", "rightthigh", "legright");
        add(joints, names, Joint.RIGHT_SHIN, "rightlowerleg", "rightknee", "rightshin");
        add(joints, names, Joint.LEFT_LEG, "leftleg", "leftthigh", "legleft");
        add(joints, names, Joint.LEFT_SHIN, "leftlowerleg", "leftknee", "leftshin");
        if (joints.stream().noneMatch(bone -> bone.joint == Joint.RIGHT_ARM || bone.joint == Joint.LEFT_ARM)) return List.of();
        int drivenJoints = joints.size();
        // These rig links sit between the joints above. YSM's idle/emote controller may
        // move them independently, which reintroduces the very pose we overrode on the limbs.
        String[] links = {"root", "mallbody", "allbody", "body", "mupbody", "upbody", "mupperbody", "upperbody",
                "downbody", "arm", "leg", "mhead", "head", "leftshoulder", "rightshoulder", "lefthand", "righthand",
                "leftwrist", "rightwrist", "leftfoot", "rightfoot"};
        Class<?> boneType = bones.get(0).getClass();
        Method[] restRotation = restRotationMethods(boneType);
        for (String link : links) {
            int index = names.indexOf(link);
            int slot = index * BONE_STRIDE;
            if (index < 0 || joints.stream().anyMatch(joint -> joint.slot == slot)) continue;
            Object bone = bones.get(index);
            Vector3f rest = new Vector3f((float) restRotation[0].invoke(bone), (float) restRotation[1].invoke(bone),
                    (float) restRotation[2].invoke(bone));
            joints.add(new Bone(slot, null, rest));
        }
        CheatNpc.LOGGER.debug("Using {} Doomsday joints and stabilizing {} rig links on YSM model with {} bones",
                drivenJoints, joints.size() - drivenJoints, names.size());
        return joints;
    }

    private static Method[] restRotationMethods(Class<?> bone) throws NoSuchMethodException {
        String[] names = Platform.isFabric()
                ? new String[]{"O00oOOOo0ooOoo0o00o00OoO", "ooO0OOoo0o0OoO00oOO0o0o0", "O0Oo000000o0OO0OOoooOoo0"}
                : new String[]{"Oo00o0OooOOo0ooOoo0oO0o0", "o0OOO0o0o0OOo000oO00o00O", "O0OooOo0oOOoOoOoOooO000o"};
        return new Method[]{bone.getMethod(names[0]), bone.getMethod(names[1]), bone.getMethod(names[2])};
    }

    private static void add(List<Bone> joints, List<String> names, Joint joint, String... aliases) {
        for (String alias : aliases) {
            int index = names.indexOf(alias);
            if (index >= 0) {
                joints.add(new Bone(index * BONE_STRIDE, joint, NEUTRAL_ROTATION));
                return;
            }
        }
    }

    @Override
    public void close() {
        saved.forEach((transforms, original) -> System.arraycopy(original, 0, transforms, 0, original.length));
        current = previous;
    }

    private record Bone(int slot, Joint joint, Vector3f rest) {}
}

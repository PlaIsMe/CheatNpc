package com.pla.cheat_npc.combat.limb;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Shares Limb by Limb's split and ragdoll transforms with the YSM skin pass. */
public final class LimbSplitRender implements AutoCloseable {
    private static LimbSplitRender current;
    private static Object body;
    private static Fields fields;
    private static boolean unavailable;
    private final LimbSplitRender previous = current;
    private final Entity owner;
    private final Object placer;
    private final float side;
    private final Object parts;
    private boolean skinPending = true;
    private PoseStack scaled;

    public LimbSplitRender(Entity owner, Object placer, float side, Object parts) {
        this.owner = owner;
        this.placer = placer;
        this.side = side;
        this.parts = parts;
        current = this;
    }

    public static void body(Object newBody) {
        body = newBody;
    }

    public static LimbSplitRender half(Object mesh) {
        if (body == null || unavailable || !LimbYsmPose.available()) return null;
        try {
            if (fields == null) fields = new Fields(body.getClass());
            Entity entity = (Entity) fields.entity.get(body);
            for (Object half : (List<?>) fields.halves.get(body)) {
                if (fields.posed.get(fields.mesh.get(half)) == mesh) {
                    return new LimbSplitRender(entity, fields.places.get(body), fields.side.getFloat(half), fields.frames.get(half));
                }
            }
        } catch (ReflectiveOperationException | LinkageError exception) {
            unavailable = true;
        }
        return null;
    }

    public static boolean skin(PoseStack poses, Object target, int light) {
        if (current == null || !current.skinPending) return false;
        current.skinPending = false;
        boolean drawn = LimbYsmPieces.drawSplit(current.owner, current.placer, current.side, current.parts, poses, target, light);
        if (!drawn) current.restoreScale();
        return drawn;
    }

    // Scale the skin and the native cut together for this submission only.
    static void scale(PoseStack poses, float scale, float pivotY) {
        current.scaled = poses;
        poses.pushPose();
        poses.translate(0, pivotY * (1 - scale) / 16, 0);
        poses.scale(scale, scale, scale);
    }

    private void restoreScale() {
        if (scaled != null) scaled.popPose();
        scaled = null;
    }

    // GrabPose and HalfRagdoll supply the animated orientation and bend.
    // The skin locates the joint on its own half, using the YSM pivot.
    record Joint(Matrix4f matrix, float bend) {}

    static Joint joint(Object parts, String name, boolean held) throws ReflectiveOperationException {
        if (held) {
            for (Object part : (List<?>) Held.LIMBS.invoke(parts)) {
                Enum<?> limb = (Enum<?>) Held.LIMB.invoke(part);
                if (!limb.name().equals(name)) continue;
                Object frame = Held.FRAME.invoke(null);
                Object pose = frame == null ? null : Held.POSE.invoke(frame);
                float bend = pose == null ? 0 : (float) Held.BEND.invoke(pose, limb);
                ModelPart model = (ModelPart) Held.PART.invoke(part);
                return new Joint(new Matrix4f().rotationZYX(model.zRot, model.yRot, model.xRot), bend);
            }
            return null;
        }
        int index = name.endsWith("_ARM") ? 0 : 1;
        return new Joint(new Matrix4f(((Matrix4f[]) fields.limbs.get(parts))[index]), ((float[]) fields.bends.get(parts))[index]);
    }

    private static final class Held {
        static final Method LIMBS, LIMB, PART, FRAME, POSE, BEND;

        static {
            try {
                String prefix = "fr.limbbylimb.client.gore.SplitRenderer$";
                LIMBS = Class.forName(prefix + "Body").getMethod("limbs");
                Class<?> part = Class.forName(prefix + "LimbPart");
                LIMB = part.getMethod("limb");
                PART = part.getMethod("part");
                Class<?> frame = Class.forName("fr.limbbylimb.client.render.mc1.EntityFrame");
                FRAME = frame.getMethod("current");
                POSE = frame.getMethod("limbs");
                BEND = POSE.getReturnType().getMethod("drawnBend", LIMB.getReturnType());
            } catch (ReflectiveOperationException failure) {
                throw new ExceptionInInitializerError(failure);
            }
        }
    }

    @Override
    public void close() {
        restoreScale();
        current = previous;
    }

    private static final class Fields {
        final Field entity, halves, places, mesh, side, posed, frames, limbs, bends;

        Fields(Class<?> bodyType) throws ReflectiveOperationException {
            entity = field(bodyType, "entity");
            halves = field(bodyType, "halves");
            places = field(bodyType, "places");
            Class<?> half = Class.forName("fr.limbbylimb.client.gore.SplitRemains$Half");
            mesh = field(half, "mesh");
            side = field(half, "side");
            frames = field(half, "frames");
            limbs = field(frames.getType(), "limbs");
            bends = field(frames.getType(), "bends");
            posed = field(mesh.getType(), "posed");
        }

        private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }
    }
}

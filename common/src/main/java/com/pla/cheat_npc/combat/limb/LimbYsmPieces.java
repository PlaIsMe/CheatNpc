package com.pla.cheat_npc.combat.limb;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.client.compat.YsmBoneLayout;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Draws a temporary limb from YSM's live, client-authorized render pass. */
public final class LimbYsmPieces {
    private static final String SEVERED_LIMB = "fr.limbbylimb.limb.SeveredLimb";
    private static final int MAX_APPEARANCES = 96;
    private static final int MAX_HEADS = 64;
    private static final float TAG_DISTANCE = 24.0F;
    private static final Set<String> HELD_PROPS = Set.of("item", "helditem", "handitem", "mainhanditem", "offhanditem",
            "blade", "knife", "spear", "phone", "staff", "pistol", "rifle", "gun", "handgun", "weapon", "handweapon", "sword", "shield", "bow", "crossbow", "trident", "prop", "handprop");
    private static final Map<UUID, Appearance> APPEARANCES = new LinkedHashMap<>(16, 0.75F, true);
    private static final Map<Entity, Appearance> DETACHED = new WeakHashMap<>();
    private static final Map<Integer, Appearance> HEADS = new LinkedHashMap<>();
    // Respawns reuse entity IDs while the previous halves can still be on the ground.
    private static final Map<Entity, SplitSkin> SPLIT_SKINS = new MapMaker().weakKeys().makeMap();
    private static final Map<UUID, Long> RETRY = new LinkedHashMap<>();
    private static Scope current;
    private static ClientLevel level;
    private static Bindings bindings;
    private static Matrix4f projection;
    private static boolean probing;
    private static boolean handsDrawn;
    private static boolean failed;

    private LimbYsmPieces() {}

    public static Scope track(Entity entity) {
        if (failed || !LimbYsmPose.available() || !LimbByLimbPower.isSupported()) return null;
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel != level) {
            APPEARANCES.clear();
            DETACHED.clear();
            HEADS.clear();
            SPLIT_SKINS.clear();
            RETRY.clear();
            level = clientLevel;
        }
        boolean capture = entity instanceof Player player && !LimbClientActor.isDisplay(player)
                || entity instanceof PlayerNpcEntity npc && npc.isYsmActive();
        if (!capture && current == null && !SEVERED_LIMB.equals(entity.getClass().getName())) return null;
        return new Scope(entity, capture);
    }

    public static void buffer(RenderType type, VertexConsumer consumer) {
        if (current != null && current.capture && !building()) {
            current.buffers.put(consumer, type);
            current.recentType = type;
        }
    }

    public static MultiBufferSource trackBuffers(Scope scope, MultiBufferSource buffers) {
        if (scope == null || !scope.capture) return buffers;
        // The local body pass is only a source for the grip. YSM can submit held items
        // separately from its skin, especially on the frame when the player switches rigs.
        VertexConsumer sink = LimbYsmPose.drawFirstPersonArmsOnly() && scope.entity == Minecraft.getInstance().player
                ? new PieceConsumer(false) : null;
        return type -> {
            VertexConsumer consumer = sink == null ? buffers.getBuffer(type) : sink;
            scope.buffers.put(consumer, type);
            scope.recentType = type;
            return consumer;
        };
    }

    public static void capture(VertexConsumer consumer, PoseStack.Pose pose, Object definition, float[] transforms, float[] other, int mode, int layer) {
        if (current == null || !current.capture || building() || current.captured || mode != 0 || layer != 0) return;
        RenderType type = current.buffers.getOrDefault(consumer, current.recentType);
        if (type == null) return;
        current.captured = true;
        UUID id = current.entity.getUUID();
        Appearance previous = APPEARANCES.get(id);
        // A local player's first appearance can come from a magnified HUD preview.
        // Replace that sample when the same model is drawn in the world.
        if (previous != null && previous.definition == definition && previous.type == type && previous.modelScale <= 4) return;
        float modelScale = pose.pose().getScale(new Vector3f()).y;
        if (modelScale > 4 && previous != null && previous.definition == definition && previous.type == type) return;
        APPEARANCES.put(id, new Appearance(definition, type, transforms.clone(), other.clone(), modelScale));
        if (APPEARANCES.size() > MAX_APPEARANCES) APPEARANCES.remove(APPEARANCES.keySet().iterator().next());
    }

    public static Matrix4f sampleProjection(Matrix4f original) {
        return projection == null ? original : projection;
    }

    public static boolean building() {
        return projection != null;
    }

    public static boolean needsCompatibilityPass() {
        return building() || probing;
    }

    public static void beginFrame() {
        handsDrawn = false;
    }

    public static boolean handsDrawn() {
        return handsDrawn;
    }

    static float heldLift(PlayerNpcEntity npc) {
        Appearance appearance = APPEARANCES.get(npc.getUUID());
        if (appearance == null || failed) return 0;
        if (Float.isNaN(appearance.height)) {
            try {
                if (bindings == null) bindings = new Bindings();
                appearance.height = bindings.height(appearance);
                CheatNpc.LOGGER.debug("YSM held model {} has visual height {}", npc.getName().getString(), appearance.height);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                appearance.height = 0;
                CheatNpc.LOGGER.debug("Could not measure the held YSM model", error);
            }
        }
        float height = appearance.height;
        // Raise the shoulders of compact models toward the unscaled humanoid grip.
        return height > 0 && height < 1.4F ? Mth.clamp((1.65F - height) * 0.5F, 0, 0.6F) : 0;
    }

    private static Appearance appearance(UUID owner) {
        Appearance cached = APPEARANCES.get(owner);
        if (cached != null || level == null || probing || !LimbYsmPose.available() || !LimbByLimbPower.isSupported()) return cached;
        long now = level.getGameTime();
        if (now < RETRY.getOrDefault(owner, Long.MIN_VALUE)) return null;
        RETRY.put(owner, now + 20);
        if (RETRY.size() > MAX_APPEARANCES) RETRY.remove(RETRY.keySet().iterator().next());
        for (Entity entity : level.entitiesForRendering()) {
            if (!entity.getUUID().equals(owner) || !(entity instanceof PlayerNpcEntity npc) || !npc.isYsmActive()) continue;
            try (Scope scope = track(npc)) {
                probing = true;
                PieceConsumer sink = new PieceConsumer(false);
                LimbYsmActor.capture(npc, trackBuffers(scope, type -> sink));
            } finally {
                probing = false;
            }
            return APPEARANCES.get(owner);
        }
        return null;
    }

    public static boolean drawLimb(Object piece, PoseStack poses, Object target, int light) {
        if (failed || current == null || !SEVERED_LIMB.equals(current.entity.getClass().getName())) return false;
        try {
            if (bindings == null) bindings = new Bindings();
            Appearance appearance = DETACHED.get(current.entity);
            if (appearance == null) {
                appearance = appearance((UUID) bindings.owner.invoke(current.entity));
                if (appearance == null) return false;
                DETACHED.put(current.entity, appearance);
            }
            Part part = Part.valueOf(((Enum<?>) bindings.limb.invoke(piece)).name());
            Mesh mesh = mesh(appearance, part);
            if (mesh == null) return false;
            poses.pushPose();
            try {
                poses.mulPose(new Quaternionf((Quaternionfc) bindings.orientation.invoke(piece)));
                float scale = (float) bindings.scale.invoke(piece);
                poses.scale(scale, scale, scale);
                return mesh.draw(poses, bindings.buffers(target), light);
            } finally {
                poses.popPose();
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed(error);
            return false;
        }
    }

    public static boolean drawHead(Object head, Object tornMesh, PoseStack poses, Object target, int light) {
        if (head == null || failed || level == null) return false;
        try {
            if (bindings == null) bindings = new Bindings();
            int id = (int) bindings.headId.invoke(head);
            Appearance appearance = HEADS.get(id);
            if (appearance == null) {
                appearance = appearance((UUID) bindings.headOwner.invoke(head));
                if (appearance == null) return false;
                HEADS.put(id, appearance);
                if (HEADS.size() > MAX_HEADS) HEADS.remove(HEADS.keySet().iterator().next());
            }
            Mesh mesh = mesh(appearance, Part.HEAD);
            if (mesh == null) return false;
            Vector3fc center = (Vector3fc) bindings.center.invoke(tornMesh);
            poses.pushPose();
            try {
                poses.translate(center.x() / 16, center.y() / 16, center.z() / 16);
                poses.scale(-1, -1, 1);
                return mesh.draw(poses, bindings.buffers(target), light);
            } finally {
                poses.popPose();
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed(error);
            return false;
        }
    }

    public static boolean useSplitPlayer() {
        // The victim camera can be the first full draw of a local player. Let
        // YSM supply its appearance once before handing off to the split pass.
        if (current == null || !(current.entity instanceof Player player) || !LimbYsmPose.active()
                || !LimbClientActor.isSplitting(player)) return false;
        Appearance appearance = APPEARANCES.get(player.getUUID());
        return appearance != null && appearance.modelScale <= 4;
    }

    public static boolean splitDrawn() {
        return current != null && current.splitDrawn;
    }

    public static boolean compactSplit(Player player) {
        if (current == null || current.entity != player || SPLIT_SKINS.isEmpty()) return false;
        Entity owner = LimbClientActor.original(player);
        SplitSkin skin = SPLIT_SKINS.get(owner);
        return skin != null && skin != SplitSkin.UNAVAILABLE && skin.scale < 0.75F
                && (current.splitDrawn || LimbClientActor.splitRemains(owner));
    }

    public static boolean drawSplit(Entity owner, Object placer, float side, Object parts, PoseStack poses, Object target, int light) {
        if (failed || owner == null || !LimbYsmPose.available()) return false;
        try {
            if (bindings == null) bindings = new Bindings();
            SplitSkin skin = SPLIT_SKINS.get(owner);
            if (skin == null) {
                if (owner instanceof PlayerNpcEntity npc) {
                    if (!npc.isYsmActive()) return false;
                } else if (!LimbYsmPlayers.renders(owner)) {
                    return false;
                }
                Appearance appearance = appearance(owner.getUUID());
                if (appearance == null) return false;
                skin = bindings.splitSkin(appearance, LimbClientActor.missingParts(owner));
                SPLIT_SKINS.put(owner, skin == null ? SplitSkin.UNAVAILABLE : skin);
            }
            if (skin == null || skin == SplitSkin.UNAVAILABLE) return false;
            MultiBufferSource buffers = bindings.buffers(target);
            skin.applyScale(placer, side, poses);
            skin.drawLimbs(placer, parts, side, poses, buffers, light);
            if (side <= 0) skin.draw(skin.right, placer, -1, poses, buffers, light);
            if (side >= 0) skin.draw(skin.left, placer, 1, poses, buffers, light);
            if (side == 0 && current != null) current.splitDrawn = true;
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            SPLIT_SKINS.put(owner, SplitSkin.UNAVAILABLE);
            CheatNpc.LOGGER.warn("Could not draw the YSM split mesh", error);
            return false;
        }
    }

    public static void drawHands(Entity entity, LimbYsmPose pose, double x, double y, double z, float partialTick,
                                 PoseStack poses, MultiBufferSource buffers, int light) {
        Appearance appearance = APPEARANCES.get(entity.getUUID());
        if (failed || appearance == null) return;
        try {
            if (bindings == null) bindings = new Bindings();
            var origin = entity.getPosition(partialTick);
            Mesh right = gripMesh(appearance, Part.RIGHT_ARM);
            Mesh left = gripMesh(appearance, Part.LEFT_ARM);
            if (pose.arm(true) != null && right == null || pose.arm(false) != null && left == null) return;
            handsDrawn = drawHand(right, 1, pose.arm(true), origin, x, y, z, poses, buffers, light);
            handsDrawn |= drawHand(left, -1, pose.arm(false), origin, x, y, z, poses, buffers, light);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed(error);
        }
    }

    private static boolean drawHand(Mesh mesh, int side, LimbYsmPose.Arm arm, Vec3 origin,
                                 double x, double y, double z, PoseStack poses, MultiBufferSource buffers, int light) {
        if (mesh == null || arm == null || mesh.size.y < 0.01F) return false;
        var reach = arm.hand().subtract(arm.shoulder());
        float length = (float) reach.length();
        if (length < 0.01F) return false;
        var center = arm.shoulder().lerp(arm.hand(), 0.5).subtract(origin);
        // Aim both straight arm meshes from the same forward grip pose. Native shoulder roll
        // includes each arm's elbow bend, which twists the flattened YSM palms differently.
        var rotation = new Quaternionf().rotationY((180 - arm.bodyYaw()) * Mth.DEG_TO_RAD).rotateX(Mth.HALF_PI);
        var direction = new Vector3f((float) reach.x / length, (float) reach.y / length, (float) reach.z / length);
        rotation.transformInverse(direction);
        rotation.rotateTo(0, -1, 0, direction.x, direction.y, direction.z);
        poses.pushPose();
        try {
            poses.translate(x + center.x, y + center.y, z + center.z);
            poses.mulPose(rotation);
            return mesh.draw(poses, buffers, light, length, side);
        } finally {
            poses.popPose();
        }
    }

    private static Mesh mesh(Appearance appearance, Part part) throws ReflectiveOperationException {
        if (appearance == null) return null;
        if (!appearance.meshes.containsKey(part)) appearance.meshes.put(part, bindings.build(appearance, part, false));
        return appearance.meshes.get(part);
    }

    private static Mesh gripMesh(Appearance appearance, Part part) throws ReflectiveOperationException {
        if (appearance.gripMeshes.isEmpty()) {
            Mesh right = bindings.build(appearance, Part.RIGHT_ARM, true);
            Mesh left = bindings.build(appearance, Part.LEFT_ARM, true);
            appearance.gripMeshes.put(Part.RIGHT_ARM, right == null ? null : bindings.grip(appearance, right, left, "right"));
            appearance.gripMeshes.put(Part.LEFT_ARM, left == null ? null : bindings.grip(appearance, left, right, "left"));
        }
        return appearance.gripMeshes.get(part);
    }

    private static void failed(Throwable error) {
        failed = true;
        APPEARANCES.clear();
        DETACHED.clear();
        HEADS.clear();
        CheatNpc.LOGGER.warn("Could not draw a detached YSM limb; using the native Limb by Limb piece", error);
    }

    public static final class Scope implements AutoCloseable {
        private final Scope previous = current;
        private final Entity entity;
        private final boolean capture;
        private final Map<VertexConsumer, RenderType> buffers = new IdentityHashMap<>();
        private RenderType recentType;
        private boolean captured;
        private boolean splitDrawn;

        private Scope(Entity entity, boolean capture) {
            this.entity = entity;
            this.capture = capture;
            current = this;
        }

        @Override public void close() {
            current = previous;
        }
    }

    private enum Part {
        HEAD("allhead", "head", "mhead"), LEFT_ARM("allleftarm", "leftarm", "armleft", "leftupperarm"),
        RIGHT_ARM("allrightarm", "rightarm", "armright", "rightupperarm"),
        LEFT_LEG("allleftleg", "leftleg", "leftthigh", "legleft"), RIGHT_LEG("allrightleg", "rightleg", "rightthigh", "legright");

        private final String[] names;

        Part(String... names) {
            this.names = names;
        }

    }

    private static final class Appearance {
        private final Object definition;
        private final RenderType type;
        private final float[] visiblePose, other;
        private final float modelScale;
        private final Map<Part, Mesh> meshes = new EnumMap<>(Part.class);
        private final Map<Part, Mesh> gripMeshes = new EnumMap<>(Part.class);
        private float height = Float.NaN;

        private Appearance(Object definition, RenderType type, float[] visiblePose, float[] other, float modelScale) {
            this.definition = definition;
            this.type = type;
            this.visiblePose = visiblePose;
            this.other = other;
            this.modelScale = modelScale;
        }
    }

    private record Mesh(RenderType type, List<Vertex> vertices, Vector3f center, Vector3f size, float palm) {
        private Mesh fitGrip(Mesh opposite) {
            boolean overlong = opposite != null && size.y > opposite.size.y * 1.5F;
            if (size.z <= 1 && !overlong) return this;
            // Some rigs bake a weapon directly into the arm. Its distant faces cannot follow a bare hand grip.
            boolean reference = opposite != null && opposite.size.z <= 0.8F;
            float depthCenter = reference ? opposite.center.z : 0;
            float halfDepth = reference ? Math.max(0.16F, opposite.size.z * 0.6F) : 0.5F;
            List<Vertex> grip = new ArrayList<>();
            for (int i = 0; i + 3 < vertices.size(); i += 4) {
                boolean inside = true;
                for (int j = i; j < i + 4; j++) {
                    Vertex v = vertices.get(j);
                    inside &= Math.abs(v.z - depthCenter) <= halfDepth;
                    if (reference) inside &= Math.abs(v.y - opposite.center.y) <= opposite.size.y * 0.52F;
                }
                if (inside) grip.addAll(vertices.subList(i, i + 4));
            }
            Mesh result = PieceConsumer.mesh(type, grip);
            CheatNpc.LOGGER.debug("YSM grip trimmed {} to {} vertices (size: {})", vertices.size(), grip.size(), result == null ? null : result.size);
            return result;
        }

        boolean draw(PoseStack poses, MultiBufferSource buffers, int light) {
            VertexConsumer buffer = buffers.getBuffer(type);
            PoseStack.Pose transform = poses.last();
            for (Vertex vertex : vertices) {
                buffer.vertex(transform.pose(), vertex.x - center.x, vertex.y - center.y, vertex.z - center.z)
                        .color(vertex.r, vertex.g, vertex.b, vertex.a).uv(vertex.u, vertex.v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(transform.normal(), vertex.nx, vertex.ny, vertex.nz).endVertex();
            }
            return true;
        }

        boolean draw(PoseStack poses, MultiBufferSource buffers, int light, float length, int side) {
            VertexConsumer buffer = buffers.getBuffer(type);
            PoseStack.Pose transform = poses.last();
            float height = size.y;
            // Turn the palms inward as rigid parts. Only the sleeve takes up the extra reach.
            float angle = side * 0.45F;
            float palm = Math.min(this.palm, length * 0.65F);
            float cos = Mth.cos(angle), sin = Mth.sin(angle);
            float scale = Math.max(0.01F, height - palm);
            float extension = (length - palm * cos) / scale;
            float shear = -sin * palm / scale;
            float determinant = Math.max(0.01F, cos * extension + shear * sin);
            Vector3f normal = new Vector3f();
            for (Vertex vertex : vertices) {
                float fromTip = vertex.y - center.y + height / 2;
                float upper = Math.max(0, (fromTip - palm) / scale);
                float x = vertex.x - center.x;
                float dx = x * cos + sin * (fromTip - height * upper);
                float y = fromTip * cos - x * sin + upper * (length - height * cos);
                // Inverse transpose of the two sections' linear transforms.
                if (upper > 0) {
                    normal.set(extension * vertex.nx + sin * vertex.ny, cos * vertex.ny - shear * vertex.nx, determinant * vertex.nz);
                    if (normal.lengthSquared() > 0) normal.normalize();
                } else {
                    normal.set(cos * vertex.nx + sin * vertex.ny, cos * vertex.ny - sin * vertex.nx, vertex.nz);
                }
                buffer.vertex(transform.pose(), dx, y - length / 2, vertex.z - center.z)
                        .color(vertex.r, vertex.g, vertex.b, vertex.a).uv(vertex.u, vertex.v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(transform.normal(), normal.x, normal.y, normal.z).endVertex();
            }
            return true;
        }
    }

    private record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz, int r, int g, int b, int a) {}

    private record SplitLimb(Vector3f pivot, Vector3f hinge, List<Vertex> vertices) {}

    private record SplitSkin(RenderType type, List<Vertex> right, List<Vertex> left, Map<Part, SplitLimb> limbs, float scale) {
        private static final SplitSkin UNAVAILABLE = new SplitSkin(null, List.of(), List.of(), Map.of(), 1);

        private void applyScale(Object placer, float side, PoseStack poses) throws ReflectiveOperationException {
            float anchor = 24;
            if (scale < 0.75F) {
                // Follow the skull grip as it falls. A short rig scaled about its feet
                // would be below the hands throughout the pull.
                Method place = side == 0 ? bindings.splitPlace : bindings.ragdollPlace;
                Vector3f grip = new Vector3f();
                place.invoke(placer, side == 0 ? 1F : side, 0F, -4.5F, 0F, grip);
                anchor = Mth.lerp(Mth.clamp((grip.y - 12) / 8, 0, 1), grip.y, 24);
            }
            LimbSplitRender.scale(poses, scale, anchor);
        }

        private void drawLimbs(Object placer, Object parts, float side, PoseStack poses, MultiBufferSource buffers, int light)
                throws ReflectiveOperationException {
            Method place = side == 0 ? bindings.splitPlace : bindings.ragdollPlace;
            VertexConsumer out = buffers.getBuffer(type);
            var matrix = poses.last();
            Vector3f eye = new Matrix4f(matrix.pose()).invertAffine().getTranslation(new Vector3f()).mul(16);
            Vector3f position = new Vector3f();
            Vector3f normal = new Vector3f();
            for (var entry : limbs.entrySet()) {
                Part part = entry.getKey();
                int sign = part == Part.RIGHT_ARM || part == Part.RIGHT_LEG ? -1 : 1;
                if (side != 0 && side != sign) continue;
                var joint = LimbSplitRender.joint(parts, part.name(), side == 0);
                if (joint == null) continue;
                SplitLimb limb = entry.getValue();
                Vector3f pivot = limb.pivot;
                Vector3f hinge = limb.hinge;
                // Evaluate the joint on the same curved surface as its torso. Rotating
                // a YSM sleeve about the vanilla shoulder makes it orbit the body.
                place.invoke(placer, (float) sign, pivot.x, pivot.y, pivot.z, position);
                Matrix4f upper = joint.matrix().setTranslation(position).translate(-pivot.x, -pivot.y, -pivot.z);
                Matrix4f lower = joint.bend() == 0 ? upper : new Matrix4f(upper)
                        .translate(hinge).rotateX(joint.bend()).translate(-hinge.x, -hinge.y, -hinge.z);
                for (int i = 0; i < limb.vertices.size(); i++) {
                    Vertex vertex = limb.vertices.get(i);
                    Matrix4f transform = vertex.y > hinge.y ? lower : upper;
                    transform.transformPosition(vertex.x, vertex.y, vertex.z, position);
                    transform.transformDirection(vertex.nx, vertex.ny, vertex.nz, normal);
                    if (i % 4 == 0 && normal.dot(eye) < normal.dot(position)) {
                        i += 3;
                        continue;
                    }
                    out.vertex(matrix.pose(), position.x / 16, position.y / 16, position.z / 16)
                            .color(vertex.r, vertex.g, vertex.b, vertex.a).uv(vertex.u, vertex.v)
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                            .normal(matrix.normal(), normal.x, normal.y, normal.z).endVertex();
                }
            }
        }

        private void draw(List<Vertex> vertices, Object placer, float side, PoseStack poses, MultiBufferSource buffers, int light)
                throws ReflectiveOperationException {
            Method place = bindings.splitPlace.getDeclaringClass().isInstance(placer) ? bindings.splitPlace : bindings.ragdollPlace;
            Map<Integer, SplitRow> rows = new HashMap<>();
            VertexConsumer out = buffers.getBuffer(type);
            var matrix = poses.last();
            Vector3f eye = new Matrix4f(matrix.pose()).invertAffine().getTranslation(new Vector3f()).mul(16);
            Vector3f point = new Vector3f();
            Vector3f normal = new Vector3f();
            for (int i = 0; i < vertices.size(); i++) {
                Vertex vertex = vertices.get(i);
                int key = Math.round(vertex.y * 2);
                SplitRow row = rows.get(key);
                if (row == null) {
                    row = SplitRow.sample(place, placer, side, key / 2F);
                    rows.put(key, row);
                }
                point.set(row.origin).fma(vertex.x, row.across).fma(vertex.y - key / 2F, row.down).fma(vertex.z, row.depth);
                normal.zero().fma(vertex.nx, row.across).fma(vertex.ny, row.down).fma(vertex.nz, row.depth);
                // The cached mesh includes both views. As in YSM, cull the back of
                // each quad or the inside-out outline hides the skin on some rigs.
                if (i % 4 == 0 && normal.dot(eye) < normal.dot(point)) {
                    i += 3;
                    continue;
                }
                out.vertex(matrix.pose(), point.x / 16, point.y / 16, point.z / 16)
                        .color(vertex.r, vertex.g, vertex.b, vertex.a).uv(vertex.u, vertex.v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(matrix.normal(), normal.x, normal.y, normal.z).endVertex();
            }
        }

        private static List<Vertex> half(List<Vertex> raw, float side) {
            List<Vertex> result = new ArrayList<>();
            for (int i = 0; i + 3 < raw.size(); i += 4) {
                List<Vertex> clipped = new ArrayList<>(5);
                Vertex previous = raw.get(i + 3);
                for (int j = 0; j < 4; j++) {
                    Vertex next = raw.get(i + j);
                    boolean inside = next.x * side >= 0;
                    boolean wasInside = previous.x * side >= 0;
                    if (inside != wasInside) {
                        float t = previous.x / (previous.x - next.x);
                        clipped.add(intersection(previous, next, t, 0, Mth.lerp(t, previous.y, next.y)));
                    }
                    if (inside) clipped.add(next);
                    previous = next;
                }
                emitPolygon(result, clipped);
            }
            return result;
        }

        private static Vertex model(Vertex vertex, float tag, float unit) {
            return new Vertex(-vertex.x * 16 * unit, 24 - (vertex.y - tag) * 16 * unit, vertex.z * 16 * unit,
                    vertex.u, vertex.v, -vertex.nx, -vertex.ny, vertex.nz, vertex.r, vertex.g, vertex.b, vertex.a);
        }

        private static Vector3f model(Vector3f pivot, float unit) {
            return new Vector3f(-pivot.x * unit, 24 - pivot.y * unit, pivot.z * unit);
        }
    }

    // Faces spanning a joint need vertices on the bend to keep the UVs on their own segment.
    private static List<Vertex> sliceAtHeight(List<Vertex> vertices, float cuff) {
        List<Vertex> result = new ArrayList<>(vertices.size());
        for (int i = 0; i < vertices.size(); i += 4) {
            List<Vertex> face = vertices.subList(i, i + 4);
            boolean above = false, below = false;
            for (Vertex v : face) {
                above |= v.y > cuff;
                below |= v.y < cuff;
            }
            if (!above || !below) {
                result.addAll(face);
                continue;
            }
            List<Vertex> sleeve = new ArrayList<>(5);
            List<Vertex> hand = new ArrayList<>(5);
            Vertex previous = face.get(3);
            for (Vertex next : face) {
                if ((previous.y - cuff) * (next.y - cuff) < 0) {
                    float t = (cuff - previous.y) / (next.y - previous.y);
                    Vertex cut = intersection(previous, next, t, Mth.lerp(t, previous.x, next.x), cuff);
                    sleeve.add(cut);
                    hand.add(cut);
                }
                if (next.y >= cuff) sleeve.add(next);
                if (next.y <= cuff) hand.add(next);
                previous = next;
            }
            emitPolygon(result, sleeve);
            emitPolygon(result, hand);
        }
        return List.copyOf(result);
    }

    private static Vertex intersection(Vertex from, Vertex to, float t, float x, float y) {
        return new Vertex(x, y, Mth.lerp(t, from.z, to.z), Mth.lerp(t, from.u, to.u), Mth.lerp(t, from.v, to.v),
                from.nx, from.ny, from.nz, from.r, from.g, from.b, from.a);
    }

    private static void emitPolygon(List<Vertex> result, List<Vertex> polygon) {
        if (polygon.size() == 4) result.addAll(polygon);
        else for (int j = 1; j + 1 < polygon.size(); j++) {
            result.add(polygon.get(0));
            result.add(polygon.get(j));
            result.add(polygon.get(j + 1));
            result.add(polygon.get(j + 1));
        }
    }

    private record SplitRow(Vector3f origin, Vector3f across, Vector3f down, Vector3f depth) {
        static SplitRow sample(Method method, Object placer, float side, float y) throws ReflectiveOperationException {
            Vector3f origin = (Vector3f) method.invoke(placer, side, 0F, y, 0F, new Vector3f());
            Vector3f across = (Vector3f) method.invoke(placer, side, 1F, y, 0F, new Vector3f());
            Vector3f depth = (Vector3f) method.invoke(placer, side, 0F, y, 1F, new Vector3f());
            across.sub(origin);
            depth.sub(origin);
            return new SplitRow(origin, across, depth.cross(across, new Vector3f()), depth);
        }
    }

    private static final class PieceConsumer implements VertexConsumer {
        private final List<Vertex> selected = new ArrayList<>();
        private final Vertex[] quad = new Vertex[4];
        private int corner;
        private int vertexCount;
        private float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        private boolean oversized;
        private final boolean record;
        private final boolean whole;
        private float x, y, z, u, v, nx, ny, nz;
        private int r = 255, g = 255, b = 255, a = 255;

        PieceConsumer(boolean record) {
            this(record, false);
        }

        PieceConsumer(boolean record, boolean whole) {
            this.record = record;
            this.whole = whole;
        }

        @Override public VertexConsumer vertex(double x, double y, double z) {
            this.x = (float) x;
            this.y = (float) y;
            this.z = (float) z;
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
            return this;
        }

        @Override public VertexConsumer uv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }

        @Override public VertexConsumer uv2(int u, int v) { return this; }

        @Override public VertexConsumer normal(float x, float y, float z) {
            nx = x;
            ny = y;
            nz = z;
            return this;
        }

        @Override public void defaultColor(int r, int g, int b, int a) { color(r, g, b, a); }

        @Override public void unsetDefaultColor() { color(255, 255, 255, 255); }

        @Override public void endVertex() {
            vertexCount++;
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
            if (!record) return;
            quad[corner++] = new Vertex(x, y, z, u, v, nx, ny, nz, r, g, b, a);
            if (corner != 4) return;
            corner = 0;
            if (oversized) return;
            for (Vertex vertex : quad) {
                if (!whole && (Math.abs(Math.abs(vertex.y) - TAG_DISTANCE) > 8 || Math.abs(vertex.x) > 8 || Math.abs(vertex.z) > 8)) return;
            }
            if (selected.size() >= (whole ? 131072 : 32768)) oversized = true;
            else selected.addAll(List.of(quad));
        }

        Mesh mesh(RenderType type) {
            return oversized ? null : mesh(type, selected);
        }

        static Mesh mesh(RenderType type, List<Vertex> vertices) {
            if (vertices.size() < 16) return null;
            Vector3f low = new Vector3f(Float.POSITIVE_INFINITY);
            Vector3f high = new Vector3f(Float.NEGATIVE_INFINITY);
            for (Vertex vertex : vertices) {
                low.min(new Vector3f(vertex.x, vertex.y, vertex.z));
                high.max(new Vector3f(vertex.x, vertex.y, vertex.z));
            }
            if (!low.isFinite() || !high.isFinite() || high.distance(low) > 5.0F) return null;
            Vector3f size = high.sub(low, new Vector3f());
            return new Mesh(type, List.copyOf(vertices), low.lerp(high, 0.5F), size, 0);
        }

    }

    private static final class Bindings {
        private final Method owner, limb, orientation, scale, center, entityBuffers;
        private final Method headId, headOwner;
        private final Method splitPlace, ragdollPlace;
        private final Field worldBuffers;
        private final Method render, rest;

        Bindings() throws ReflectiveOperationException {
            owner = Class.forName(SEVERED_LIMB).getMethod("owner");
            Class<?> piece = Class.forName("fr.limbbylimb.client.gore.SeveredLimbDrawing$Piece");
            limb = piece.getMethod("limb");
            orientation = piece.getMethod("orientation");
            scale = piece.getMethod("scale");
            center = Class.forName("fr.limbbylimb.client.gore.TornMesh").getMethod("center");
            Class<?> drawnHead = Class.forName("fr.limbbylimb.client.gore.Decapitations$DrawnHead");
            headId = drawnHead.getMethod("id");
            headOwner = drawnHead.getMethod("owner");
            splitPlace = Class.forName("fr.limbbylimb.client.grab.SplitPose").getMethod("place", float.class, float.class, float.class, float.class, Vector3f.class);
            ragdollPlace = Class.forName("fr.limbbylimb.client.gore.SplitStrandMesh$Halves").getMethod("place", float.class, float.class, float.class, float.class, Vector3f.class);
            ragdollPlace.setAccessible(true);
            entityBuffers = Class.forName("fr.limbbylimb.client.render.mc1.BufferTarget").getMethod("buffers");
            worldBuffers = Class.forName("fr.limbbylimb.client.render.mc1.WorldTarget").getDeclaredField("buffers");
            worldBuffers.setAccessible(true);
            boolean fabric = Platform.isFabric();
            String ysm = "com.elfmcys.yesstevemodel.";
            Class<?> definition = Class.forName(ysm + (fabric ? "oO0OoOoO0000oOOO0OO0O0oo" : "OOoOoooOOooO0o0000o0O0o0"));
            Class<?> renderer = Class.forName(ysm + (fabric ? "oo0o0o0O0o0o00OOOOOooOOo" : "ooOOo000OOO0ooO0oo0ooooO"));
            rest = definition.getMethod(fabric ? "OoooO000OO0OoO0o0o0ooooO" : "o0OOooo0o0OO00OoOOOo0o0O");
            render = renderer.getMethod(fabric ? "OoOo0OooO0OOO0Oo00000o00" : "Oo0Oo0o00O00Oo0OOoOOoooo",
                    VertexConsumer.class, PoseStack.Pose.class, definition, float[].class, float[].class,
                    int.class, int.class, int.class, int.class, float.class, float.class, float.class, float.class);
        }

        MultiBufferSource buffers(Object target) throws ReflectiveOperationException {
            return (MultiBufferSource) (entityBuffers.getDeclaringClass().isInstance(target) ? entityBuffers.invoke(target) : worldBuffers.get(target));
        }

        Mesh build(Appearance appearance, Part part, boolean grip) throws ReflectiveOperationException {
            List<String> bones = YsmBoneLayout.names(YsmBoneLayout.bones(appearance.definition));
            List<String> gripBones = grip ? bones : List.of();
            for (String name : part.names) {
                int index = bones.indexOf(name);
                if (index < 0) continue;
                Mesh mesh = build(appearance, part, index, gripBones, true);
                if (mesh == null) mesh = build(appearance, part, index, gripBones, false);
                if (mesh != null) return mesh;
            }
            return null;
        }

        float height(Appearance appearance) throws ReflectiveOperationException {
            PieceConsumer consumer = sample(appearance, neutral(appearance, true), new PieceConsumer(false));
            float height = (consumer.maxY - consumer.minY) * appearance.modelScale;
            return Float.isFinite(height) ? height : 0;
        }

        private Mesh build(Appearance appearance, Part part, int index, List<String> gripBones, boolean visibleOnly) throws ReflectiveOperationException {
            float[] pose = neutral(appearance, visibleOnly);
            int slot = index * YsmBoneLayout.STRIDE;
            if (slot + 8 >= pose.length) return null;
            pose[slot + 4] += TAG_DISTANCE * 16;
            if (!gripBones.isEmpty()) {
                // Move held props out of the sample with their descendants. Hidden bones can still have visible children.
                pose[slot] = pose[slot + 1] = pose[slot + 2] = 0;
                boolean pistol = gripBones.contains("pistollocator");
                for (int i = 0; i < gripBones.size(); i++) {
                    int bone = i * YsmBoneLayout.STRIDE;
                    if (bone + 5 >= pose.length || !heldProp(gripBones.get(i), pistol)) continue;
                    float separation = TAG_DISTANCE * 16 * 5;
                    pose[bone + 3] += separation;
                    pose[bone + 4] += separation;
                    pose[bone + 5] += separation;
                }
            }
            PieceConsumer consumer = new PieceConsumer(true);
            if (part == Part.LEFT_ARM || part == Part.RIGHT_ARM) {
                // YSM rejects back-facing quads before handing vertices to the consumer. Two
                // opposed oblique views keep the coordinates identical and expose both sides.
                Matrix4f view = new Matrix4f().scaling(0.004F).rotateX(0.57F).rotateY(-0.81F);
                sample(appearance, pose.clone(), consumer, view);
                sample(appearance, pose, consumer, view.scaleLocal(-1, 1, -1));
            } else {
                sample(appearance, pose, consumer);
            }
            Mesh mesh = consumer.mesh(appearance.type);
            CheatNpc.LOGGER.debug("YSM {} {} selected {} of {} vertices (size: {})",
                    gripBones.isEmpty() ? "piece" : "grip", part, consumer.selected.size(), consumer.vertexCount,
                    mesh == null ? null : mesh.size);
            return mesh;
        }

        // Use the rig's wrist when available. A hanging sleeve can extend well past the fingers.
        private Mesh grip(Appearance appearance, Mesh raw, Mesh opposite, String side) throws ReflectiveOperationException {
            Mesh mesh = raw.fitGrip(opposite);
            if (mesh == null || mesh.size.y < 0.01F) return null;
            float top = mesh.center.y + mesh.size.y / 2;
            float tip = top - mesh.size.y;
            float cuff = tip + mesh.size.y / 3;
            List<?> bones = YsmBoneLayout.bones(appearance.definition);
            List<String> names = YsmBoneLayout.names(bones);
            int arm = names.indexOf(side + "arm");
            int hand = names.indexOf(side + "hand");
            if (hand < 0) hand = names.indexOf(side + "wrist");
            if (arm >= 0 && hand >= 0) {
                float shoulder = TAG_DISTANCE + YsmBoneLayout.pivot(bones.get(arm)).y / 16;
                float wrist = TAG_DISTANCE + YsmBoneLayout.pivot(bones.get(hand)).y / 16;
                float span = shoulder - wrist;
                if (Math.abs(shoulder - top) < 0.32F && span > 0.2F && wrist > tip && wrist < top - 0.15F) {
                    tip = Math.max(tip, wrist - span * 0.20F);
                    cuff = Math.min(wrist + span * 0.12F, (top + tip) / 2);
                }
            }
            Vector3f center = new Vector3f(mesh.center);
            Vector3f size = new Vector3f(mesh.size);
            center.y = (tip + top) / 2;
            size.y = top - tip;
            return new Mesh(mesh.type, sliceAtHeight(mesh.vertices, cuff), center, size, cuff - tip);
        }

        private static boolean heldProp(String name, boolean pistol) {
            if (pistol && name.equals("p12")) return true;
            if (name.startsWith("left")) name = name.substring(4);
            else if (name.startsWith("right")) name = name.substring(5);
            else if (name.endsWith("left")) name = name.substring(0, name.length() - 4);
            else if (name.endsWith("right")) name = name.substring(0, name.length() - 5);
            while (!name.isEmpty() && Character.isDigit(name.charAt(name.length() - 1))) name = name.substring(0, name.length() - 1);
            return HELD_PROPS.contains(name) || name.endsWith("sword") || name.equals("weapen");
        }

        private static void hideBone(float[] pose, int slot) {
            if (slot < 0 || slot + 10 >= pose.length) return;
            pose[slot + 6] = pose[slot + 7] = pose[slot + 8] = 0;
            pose[slot + 9] = pose[slot + 10] = 1;
        }

        SplitSkin splitSkin(Appearance appearance, Set<?> missing) throws ReflectiveOperationException {
            float[] pose = neutral(appearance, true);
            List<?> nodes = YsmBoneLayout.bones(appearance.definition);
            List<String> bones = YsmBoneLayout.names(nodes);
            // Separate the four bone subtrees in one sampling pass. Sleeves, fingers
            // and boots follow the same joint even when they cross the cut plane.
            Part[] tags = {null, Part.RIGHT_ARM, Part.LEFT_ARM, Part.RIGHT_LEG, Part.LEFT_LEG};
            Map<Part, List<Vertex>> limbs = new EnumMap<>(Part.class);
            Map<Part, Vector3f> pivots = new EnumMap<>(Part.class);
            float shoulderHeight = 0;
            int shoulders = 0;
            for (int i = 1; i < tags.length; i++) {
                Part part = tags[i];
                for (String name : part.names) {
                    int slot = bones.indexOf(name) * YsmBoneLayout.STRIDE;
                    if (slot < 0 || slot + 10 >= pose.length) continue;
                    Vector3f pivot = YsmBoneLayout.pivot(nodes.get(slot / YsmBoneLayout.STRIDE));
                    pivots.put(part, pivot);
                    if ((part == Part.LEFT_ARM || part == Part.RIGHT_ARM) && pivot.y > 0 && pivot.isFinite()) {
                        shoulderHeight += pivot.y;
                        shoulders++;
                    }
                    if (missing.stream().anyMatch(limb -> ((Enum<?>) limb).name().equals(part.name()))) {
                        hideBone(pose, slot);
                    } else {
                        pose[slot] = pose[slot + 1] = pose[slot + 2] = 0;
                        pose[slot + 4] += i * TAG_DISTANCE * 16;
                        limbs.put(part, new ArrayList<>());
                    }
                    break;
                }
            }
            // Fit the authored rig into SplitPose's 22 pixels from sole to shoulder.
            // Undo that conversion at draw time so compact skins keep their size.
            float unit = shoulders == 0 ? 1 : Mth.clamp(22 * shoulders / shoulderHeight, 0.25F, 8);
            PieceConsumer consumer = new PieceConsumer(true, true);
            Matrix4f view = new Matrix4f().scaling(0.004F).rotateX(0.57F).rotateY(-0.81F);
            sample(appearance, pose.clone(), consumer, view);
            sample(appearance, pose, consumer, view.scaleLocal(-1, 1, -1));
            if (consumer.oversized || consumer.selected.isEmpty()) return null;
            List<Vertex> body = new ArrayList<>();
            for (int i = 0; i < consumer.selected.size(); i += 4) {
                int tag = Math.round(consumer.selected.get(i).y / TAG_DISTANCE);
                if (tag < 0 || tag >= tags.length) continue;
                List<Vertex> group = tag == 0 ? body : limbs.get(tags[tag]);
                if (group == null) continue;
                for (int j = i; j < i + 4; j++) group.add(SplitSkin.model(consumer.selected.get(j), tag * TAG_DISTANCE, unit));
            }
            Map<Part, SplitLimb> joints = new EnumMap<>(Part.class);
            for (var entry : limbs.entrySet()) {
                Part part = entry.getKey();
                Vector3f pivot = SplitSkin.model(pivots.get(part), unit);
                boolean arm = part == Part.LEFT_ARM || part == Part.RIGHT_ARM;
                String side = part == Part.RIGHT_ARM || part == Part.RIGHT_LEG ? "right" : "left";
                int index = bones.indexOf(side + (arm ? "forearm" : "lowerleg"));
                if (index < 0) index = bones.indexOf(side + (arm ? "elbow" : "knee"));
                Vector3f hinge = index < 0 ? null : SplitSkin.model(YsmBoneLayout.pivot(nodes.get(index)), unit);
                if (hinge == null || !hinge.isFinite() || hinge.y <= pivot.y) {
                    hinge = new Vector3f(pivot).add(0, arm ? 4 : 6, 0);
                }
                joints.put(part, new SplitLimb(pivot, hinge, sliceAtHeight(entry.getValue(), hinge.y)));
            }
            var right = SplitSkin.half(body, -1);
            var left = SplitSkin.half(body, 1);
            CheatNpc.LOGGER.debug("YSM split mesh uses {} right and {} left vertices, {} limb groups", right.size(), left.size(), limbs.size());
            float scale = appearance.modelScale / unit;
            return right.isEmpty() || left.isEmpty() || !(scale > 0) || !Float.isFinite(scale)
                    ? null : new SplitSkin(appearance.type, right, left, joints, scale);
        }

        private float[] neutral(Appearance appearance, boolean visibleOnly) throws ReflectiveOperationException {
            float[] pose = ((float[]) rest.invoke(appearance.definition)).clone();
            // Keep the live model's hidden accessories out of the neutral limb mesh.
            if (visibleOnly && appearance.visiblePose.length == pose.length) {
                for (int bone = 0; bone + 10 < pose.length; bone += YsmBoneLayout.STRIDE) {
                    pose[bone + 9] = appearance.visiblePose[bone + 9];
                    pose[bone + 10] = appearance.visiblePose[bone + 10];
                    if (appearance.visiblePose[bone + 6] == 0 && appearance.visiblePose[bone + 7] == 0
                            && appearance.visiblePose[bone + 8] == 0) {
                        pose[bone + 6] = pose[bone + 7] = pose[bone + 8] = 0;
                    }
                }
            }
            return pose;
        }

        private PieceConsumer sample(Appearance appearance, float[] pose, PieceConsumer consumer) throws ReflectiveOperationException {
            return sample(appearance, pose, consumer, new Matrix4f().scaling(0.004F));
        }

        private PieceConsumer sample(Appearance appearance, float[] pose, PieceConsumer consumer, Matrix4f view) throws ReflectiveOperationException {
            Matrix4f previous = projection;
            projection = view;
            try {
                render.invoke(null, consumer, new PoseStack().last(), appearance.definition, pose, appearance.other.clone(),
                        0, 0, 0xF000F0, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
            } finally {
                projection = previous;
            }
            return consumer;
        }
    }
}

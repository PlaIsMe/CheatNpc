package com.pla.cheat_npc.combat.tenrings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;

/** Client bindings for the native 0.18.0 playback clock, poses and actor pass. */
final class DoomsdayClientCast {
    private static DoomsdayClientCast instance;
    private static boolean unavailable;

    private final Field shows;
    private final Field playerCast;
    private final Field cast;
    private final Field frame;
    private final Method yaw;
    private final Method source;
    private final Method playhead;
    private final Method world;
    private final Method filmProjection;
    private final Method filmEye;
    private final Method filmCamera;
    private final Method actorShot;
    private final Method ledge;
    private final Constructor<?> form;
    private final Map<Joint, Field> joints = new EnumMap<>(Joint.class);

    private DoomsdayClientCast() throws ReflectiveOperationException {
        Class<?> client = Class.forName("dev.tenrings.RingsClient");
        Class<?> show = Class.forName("dev.tenrings.RingsClient$Show");
        Class<?> packet = Class.forName("dev.tenrings.TenRings$Cast");
        Class<?> orbit = Class.forName("dev.tenrings.Orbit");
        Class<?> pose = Class.forName("dev.tenrings.Form");
        shows = field(client, "shows");
        playerCast = field(client, "PLAYER");
        cast = field(show, "cast");
        frame = field(show, "frame");
        yaw = packet.getDeclaredMethod("yaw");
        source = packet.getDeclaredMethod("source");
        yaw.setAccessible(true);
        source.setAccessible(true);
        playhead = method(orbit, "playhead", float.class);
        world = method(Class.forName("dev.tenrings.PlayerCast"), "world", AbstractClientPlayer.class, PlayerRenderer.class,
                packet, float.class, PoseStack.class, MultiBufferSource.class, int.class, float.class);
        Class<?> camera = Class.forName("dev.tenrings.Orbit$Camera");
        filmProjection = method(camera, "vp");
        filmEye = method(camera, "eye");
        filmCamera = method(orbit, "camera", float.class, float.class);
        actorShot = method(orbit, "actorShot", float.class);
        ledge = method(orbit, "ledge", float.class);
        form = pose.getDeclaredConstructor(float.class);
        form.setAccessible(true);
        for (Joint joint : Joint.values()) joints.put(joint, field(pose, joint.nativeField));
    }

    static DoomsdayClientCast get() {
        if (instance != null || unavailable) return instance;
        String id = "tenrings";
        if (!Platform.isModLoaded(id) || !"0.18.0".equals(Platform.getMod(id).getVersion())) {
            unavailable = true;
            return null;
        }
        try {
            instance = new DoomsdayClientCast();
        } catch (ReflectiveOperationException | LinkageError error) {
            unavailable = true;
            CheatNpc.LOGGER.warn("Could not load Doomsday's client actor and pose bindings", error);
        }
        return instance;
    }

    Frame forNpc(PlayerNpcEntity npc) throws ReflectiveOperationException {
        Object show = ((Map<?, ?>) shows.get(null)).get(npc.getUUID());
        if (show == null || !npc.isAlive() || npc.isInvisible()) return null;
        Object packet = cast.get(show);
        if (npc.position().distanceToSqr((Vec3) source.invoke(packet)) >= 4) return null;
        float motionFrame = (float) playhead.invoke(null, frame.getFloat(show));
        return new Frame(packet, motionFrame, (float) yaw.invoke(packet));
    }

    Map<Joint, Matrix4f> joints(float motionFrame) throws ReflectiveOperationException {
        Object keyframe = form.newInstance(motionFrame);
        Map<Joint, Matrix4f> result = new EnumMap<>(Joint.class);
        for (var entry : joints.entrySet()) result.put(entry.getKey(), (Matrix4f) entry.getValue().get(keyframe));
        return result;
    }

    boolean renderVanilla(PlayerNpcEntity npc, Frame playback, PoseStack poses, MultiBufferSource buffers, int light, float partial) throws ReflectiveOperationException {
        AbstractClientPlayer proxy = DoomsdayClientView.display(npc);
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(proxy) instanceof PlayerRenderer renderer)) return false;
        return (boolean) world.invoke(playerCast.get(null), proxy, renderer, playback.packet, playback.motionFrame, poses, buffers, light, partial);
    }

    FilmCamera filmCamera(float frame, float aspect) throws ReflectiveOperationException {
        if (!(boolean) actorShot.invoke(null, frame)) return null;
        Object camera = filmCamera.invoke(null, frame, aspect);
        Matrix4f projection = (Matrix4f) filmProjection.invoke(camera);
        Vector3f eye = (Vector3f) filmEye.invoke(camera);
        if (frame > 1184.0F) {
            // The closing ledge shot shifts the actor's camera with the platform.
            float height = (float) ledge.invoke(null, frame);
            projection = new Matrix4f(projection).translate(0, height, 0);
            eye = new Vector3f(eye).sub(0, height, 0);
        }
        return new FilmCamera(projection, eye);
    }

    private static Method method(Class<?> owner, String name, Class<?>... parameters) throws ReflectiveOperationException {
        Method method = owner.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    record Frame(Object packet, float motionFrame, float yaw) {}
    record FilmCamera(Matrix4f projection, Vector3f eye) {}

    // Doomsday names its limbs from the camera's side of the actor.
    enum Joint {
        TORSO("torso", null), HEAD("head", TORSO),
        RIGHT_ARM("leftArm", TORSO), RIGHT_FOREARM("foreL", RIGHT_ARM),
        LEFT_ARM("rightArm", TORSO), LEFT_FOREARM("foreR", LEFT_ARM),
        RIGHT_LEG("leftLeg", TORSO), RIGHT_SHIN("shinL", RIGHT_LEG),
        LEFT_LEG("rightLeg", TORSO), LEFT_SHIN("shinR", LEFT_LEG);

        private final String nativeField;
        final Joint parent;

        Joint(String nativeField, Joint parent) {
            this.nativeField = nativeField;
            this.parent = parent;
        }
    }
}

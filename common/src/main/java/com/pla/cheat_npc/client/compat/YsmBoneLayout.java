package com.pla.cheat_npc.client.compat;

import dev.architectury.platform.Platform;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** YSM 2.6.5's bone order, shared by the two animation adapters. */
public final class YsmBoneLayout {
    public static final int STRIDE = 12;

    private YsmBoneLayout() {}

    public static List<?> bones(Object definition) throws ReflectiveOperationException {
        return (List<?>) definition.getClass().getMethod(nameMethod()).invoke(definition);
    }

    public static List<String> names(List<?> bones) throws ReflectiveOperationException {
        if (bones.isEmpty()) return List.of();
        Method method = bones.get(0).getClass().getMethod(nameMethod());
        List<String> names = new ArrayList<>(bones.size());
        for (Object bone : bones) names.add(((String) method.invoke(bone)).toLowerCase(Locale.ROOT).replace("_", ""));
        return names;
    }

    public static Method[] restRotationMethods(Class<?> bone) throws NoSuchMethodException {
        String[] names = Platform.isFabric()
                ? new String[]{"O00oOOOo0ooOoo0o00o00OoO", "ooO0OOoo0o0OoO00oOO0o0o0", "O0Oo000000o0OO0OOoooOoo0"}
                : new String[]{"Oo00o0OooOOo0ooOoo0oO0o0", "o0OOO0o0o0OOo000oO00o00O", "O0OooOo0oOOoOoOoOooO000o"};
        return new Method[]{bone.getMethod(names[0]), bone.getMethod(names[1]), bone.getMethod(names[2])};
    }

    public static Vector3f restRotation(Object bone, Method[] axes) throws ReflectiveOperationException {
        return new Vector3f((float) axes[0].invoke(bone), (float) axes[1].invoke(bone), (float) axes[2].invoke(bone));
    }

    /** Model-space pivot in YSM pixels, measured up from the feet. */
    public static Vector3f pivot(Object bone) throws ReflectiveOperationException {
        Class<?> type = bone.getClass();
        String[] axes = Platform.isFabric()
                ? new String[]{"OOO0OOOoO0oOooO00Oo00oOO", "OO0OOo0o0oOOOOoOO00O0o0O", "o0OO00OoOo0oOoOOo0OOOO00"}
                : new String[]{"Ooooo0oooO0oooOOOoO0000O", "oo0OoO00oOoo000O0000o0oo", "oooooooOOoOOoO00OooOo00O"};
        return new Vector3f((float) type.getMethod(axes[0]).invoke(bone), (float) type.getMethod(axes[1]).invoke(bone),
                (float) type.getMethod(axes[2]).invoke(bone));
    }

    private static String nameMethod() {
        return Platform.isFabric() ? "OoOo0OooO0OOO0Oo00000o00" : "Oo0Oo0o00O00Oo0OOoOOoooo";
    }
}

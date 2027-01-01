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
                ? new String[]{"o0o0oO0o00o0ooOooO00O0OO", "oo0ooOoOO00ooO0OoOOoOoOo", "O0O00O0000OoOooO0OO00Ooo"}
                : new String[]{"ooOooOO0oO00o00o0o0oOOoO", "OOo0O00Ooo00O0Ooo0OoOo0o", "OO0Oo0O00OOOo0oOo0oooooO"};
        return new Method[]{bone.getMethod(names[0]), bone.getMethod(names[1]), bone.getMethod(names[2])};
    }

    public static Vector3f restRotation(Object bone, Method[] axes) throws ReflectiveOperationException {
        return new Vector3f((float) axes[0].invoke(bone), (float) axes[1].invoke(bone), (float) axes[2].invoke(bone));
    }

    /** Model-space pivot in YSM pixels, measured up from the feet. */
    public static Vector3f pivot(Object bone) throws ReflectiveOperationException {
        Class<?> type = bone.getClass();
        String[] axes = Platform.isFabric()
                ? new String[]{"OooOO0000OoO00o00OoOooOo", "oOoO0OOO000OooO0OoooOOO0", "Oo0OO0o0Ooo0OO0o0oOo00oo"}
                : new String[]{"O0o0OoOOooOo0O0OOoo0Oo00", "OoooO0OO0000O00oo0Oo00OO", "oOOO00ooO0oOOoOOo0OoOOOo"};
        return new Vector3f((float) type.getMethod(axes[0]).invoke(bone), (float) type.getMethod(axes[1]).invoke(bone),
                (float) type.getMethod(axes[2]).invoke(bone));
    }

    private static String nameMethod() {
        return Platform.isFabric() ? "OO0ooo0OooOoO0OoO0ooOO0o" : "oOo0OO0O0o000OO0O000oo0o";
    }
}

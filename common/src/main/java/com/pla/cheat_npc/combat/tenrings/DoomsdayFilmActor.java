package com.pla.cheat_npc.combat.tenrings;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.tenrings.mixin.NpcYsmRendererAccess;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.system.MemoryStack;

/** Renders the YSM actor with its game materials, then composites it into Doomsday's HDR stage. */
public final class DoomsdayFilmActor {
    private static final int TEXTURE_UNITS = 12;
    private static boolean failed;
    private static MultiBufferSource.BufferSource filmBuffers;
    private static TextureTarget actorTarget;
    private static int compositeProgram;
    private static boolean prepared;

    private DoomsdayFilmActor() {}

    public static void prepare(float frame, int targetWidth, int targetHeight) {
        prepared = false;
        PlayerNpcEntity npc = DoomsdayClientView.filmNpc();
        Minecraft mc = Minecraft.getInstance();
        if (failed || npc == null || !npc.isYsmActive() || targetWidth <= 0 || targetHeight <= 0
                || !(mc.getEntityRenderDispatcher().getRenderer(npc) instanceof NpcYsmRendererAccess access)) return;
        DoomsdayClientCast binding = DoomsdayClientCast.get();
        if (binding == null) return;
        DoomsdayClientCast.FilmCamera camera;
        try {
            camera = binding.filmCamera(frame, (float) targetWidth / targetHeight);
        } catch (ReflectiveOperationException error) {
            failed = true;
            CheatNpc.LOGGER.warn("Could not read Doomsday's cinematic camera", error);
            return;
        }
        if (camera == null) return;
        int program = GL32C.glGetInteger(GL32C.GL_CURRENT_PROGRAM);
        int vao = GL32C.glGetInteger(GL32C.GL_VERTEX_ARRAY_BINDING);
        int arrayBuffer = GL32C.glGetInteger(GL32C.GL_ARRAY_BUFFER_BINDING);
        int depth = GL32C.glGetInteger(GL32C.GL_DEPTH_FUNC);
        int activeTexture = GL32C.glGetInteger(GL32C.GL_ACTIVE_TEXTURE);
        int[] textures = new int[TEXTURE_UNITS];
        int[] shaderTextures = new int[textures.length];
        boolean blend = GL32C.glIsEnabled(GL32C.GL_BLEND);
        boolean cull = GL32C.glIsEnabled(GL32C.GL_CULL_FACE);
        boolean depthTest = GL32C.glIsEnabled(GL32C.GL_DEPTH_TEST);
        boolean depthWrite = GL32C.glGetBoolean(GL32C.GL_DEPTH_WRITEMASK);
        boolean scissor = GL32C.glIsEnabled(GL32C.GL_SCISSOR_TEST);
        boolean stencil = GL32C.glIsEnabled(GL32C.GL_STENCIL_TEST);
        int srcRgb = GL32C.glGetInteger(GL32C.GL_BLEND_SRC_RGB);
        int dstRgb = GL32C.glGetInteger(GL32C.GL_BLEND_DST_RGB);
        int srcAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_DST_ALPHA);
        int drawTarget = GL32C.glGetInteger(GL32C.GL_DRAW_FRAMEBUFFER_BINDING);
        int readTarget = GL32C.glGetInteger(GL32C.GL_READ_FRAMEBUFFER_BINDING);
        int x;
        int y;
        int width;
        int height;
        boolean writeRed;
        boolean writeGreen;
        boolean writeBlue;
        boolean writeAlpha;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var viewport = stack.mallocInt(4);
            GL32C.glGetIntegerv(GL32C.GL_VIEWPORT, viewport);
            x = viewport.get(0);
            y = viewport.get(1);
            width = viewport.get(2);
            height = viewport.get(3);
            var mask = stack.malloc(4);
            GL32C.glGetBooleanv(GL32C.GL_COLOR_WRITEMASK, mask);
            writeRed = mask.get(0) != 0;
            writeGreen = mask.get(1) != 0;
            writeBlue = mask.get(2) != 0;
            writeAlpha = mask.get(3) != 0;
        }
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        float[] shaderColor = RenderSystem.getShaderColor().clone();
        var projection = RenderSystem.getProjectionMatrix();
        var sorting = RenderSystem.getVertexSorting();
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        // The stage binds its HDR textures through raw OpenGL. Synchronize Mojang's cached
        // bindings before Minecraft's shaders sample the YSM skin, overlay and lightmap.
        for (int unit = 0; unit < textures.length; unit++) {
            int glUnit = GL32C.GL_TEXTURE0 + unit;
            GL32C.glActiveTexture(glUnit);
            textures[unit] = GL32C.glGetInteger(GL32C.GL_TEXTURE_BINDING_2D);
            shaderTextures[unit] = RenderSystem.getShaderTexture(unit);
            bindTexture(glUnit, 0);
        }
        bindTexture(GL32C.GL_TEXTURE0, 0);
        try {
            GL32C.glDisable(GL32C.GL_SCISSOR_TEST);
            GL32C.glDisable(GL32C.GL_STENCIL_TEST);
            RenderSystem.colorMask(true, true, true, true);
            GL32C.glColorMask(true, true, true, true);
            // Oculus may leave depth writes disabled after drawing the world.
            RenderSystem.depthMask(true);
            GL32C.glDepthMask(true);
            RenderSystem.enableDepthTest();
            GL32C.glEnable(GL32C.GL_DEPTH_TEST);
            RenderSystem.depthFunc(GL32C.GL_LEQUAL);
            GL32C.glDepthFunc(GL32C.GL_LEQUAL);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            if (actorTarget == null) {
                actorTarget = new TextureTarget(targetWidth, targetHeight, true, Minecraft.ON_OSX);
                actorTarget.setClearColor(0, 0, 0, 0);
            } else if (actorTarget.width != targetWidth || actorTarget.height != targetHeight) {
                actorTarget.resize(targetWidth, targetHeight, Minecraft.ON_OSX);
            }
            actorTarget.clear(Minecraft.ON_OSX);
            actorTarget.bindWrite(true);
            view.setIdentity();
            RenderSystem.applyModelViewMatrix();
            var eye = camera.eye();
            RenderSystem.setProjectionMatrix(camera.projection(), VertexSorting.byDistance(eye.x, eye.y, eye.z));
            RenderSystem.setShaderFogStart(64);
            RenderSystem.setShaderFogEnd(128);
            mc.gameRenderer.lightTexture().turnOnLightLayer();
            mc.gameRenderer.overlayTexture().setupOverlayColor();
            if (filmBuffers == null) filmBuffers = MultiBufferSource.immediate(new BufferBuilder(8192));
            prepared = DoomsdayActorRender.renderYsm(access.cheatNpc$ysm(), npc, binding, frame, 180f, mc.getFrameTime(), new PoseStack(), filmBuffers, LightTexture.FULL_BRIGHT);
            filmBuffers.endBatch();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            prepared = false;
            failed = true;
            CheatNpc.LOGGER.warn("Could not draw YSM with the cinematic camera", error);
        } finally {
            view.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            RenderSystem.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
            GL32C.glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, drawTarget);
            GL32C.glBindFramebuffer(GL32C.GL_READ_FRAMEBUFFER, readTarget);
            GL32C.glViewport(x, y, width, height);
            RenderSystem.depthFunc(depth);
            RenderSystem.depthMask(depthWrite);
            RenderSystem.colorMask(writeRed, writeGreen, writeBlue, writeAlpha);
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            GL32C.glDepthFunc(depth);
            GL32C.glDepthMask(depthWrite);
            GL32C.glColorMask(writeRed, writeGreen, writeBlue, writeAlpha);
            GL32C.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
            if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
            if (depthTest) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
            restoreCapability(GL32C.GL_BLEND, blend);
            restoreCapability(GL32C.GL_CULL_FACE, cull);
            restoreCapability(GL32C.GL_DEPTH_TEST, depthTest);
            restoreCapability(GL32C.GL_SCISSOR_TEST, scissor);
            restoreCapability(GL32C.GL_STENCIL_TEST, stencil);
            GL32C.glUseProgram(program);
            GL32C.glBindVertexArray(vao);
            GL32C.glBindBuffer(GL32C.GL_ARRAY_BUFFER, arrayBuffer);
            for (int unit = 0; unit < textures.length; unit++) {
                bindTexture(GL32C.GL_TEXTURE0 + unit, textures[unit]);
                RenderSystem.setShaderTexture(unit, shaderTextures[unit]);
            }
            GlStateManager._activeTexture(activeTexture);
            GL32C.glActiveTexture(activeTexture);
        }
    }

    public static boolean drawPrepared(float frame) {
        if (!prepared) return false;
        prepared = false;
        int program = GL32C.glGetInteger(GL32C.GL_CURRENT_PROGRAM);
        int activeTexture = GL32C.glGetInteger(GL32C.GL_ACTIVE_TEXTURE);
        int[] textures = new int[2];
        for (int unit = 0; unit < textures.length; unit++) {
            GL32C.glActiveTexture(GL32C.GL_TEXTURE0 + unit);
            textures[unit] = GL32C.glGetInteger(GL32C.GL_TEXTURE_BINDING_2D);
        }
        boolean blend = GL32C.glIsEnabled(GL32C.GL_BLEND);
        boolean cull = GL32C.glIsEnabled(GL32C.GL_CULL_FACE);
        boolean depthTest = GL32C.glIsEnabled(GL32C.GL_DEPTH_TEST);
        boolean depthWrite = GL32C.glGetBoolean(GL32C.GL_DEPTH_WRITEMASK);
        int depthFunc = GL32C.glGetInteger(GL32C.GL_DEPTH_FUNC);
        int srcRgb = GL32C.glGetInteger(GL32C.GL_BLEND_SRC_RGB);
        int dstRgb = GL32C.glGetInteger(GL32C.GL_BLEND_DST_RGB);
        int srcAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_DST_ALPHA);
        try {
            compositeActor(frame);
            return true;
        } catch (RuntimeException | LinkageError error) {
            failed = true;
            CheatNpc.LOGGER.warn("Could not composite YSM into the Doomsday film", error);
            return false;
        } finally {
            GL32C.glUseProgram(program);
            for (int unit = 0; unit < textures.length; unit++) {
                GL32C.glActiveTexture(GL32C.GL_TEXTURE0 + unit);
                GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, textures[unit]);
            }
            GL32C.glActiveTexture(activeTexture);
            GL32C.glDepthFunc(depthFunc);
            GL32C.glDepthMask(depthWrite);
            GL32C.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            restoreCapability(GL32C.GL_BLEND, blend);
            restoreCapability(GL32C.GL_CULL_FACE, cull);
            restoreCapability(GL32C.GL_DEPTH_TEST, depthTest);
        }
    }

    private static void restoreCapability(int capability, boolean enabled) {
        if (enabled) GL32C.glEnable(capability); else GL32C.glDisable(capability);
    }

    private static void bindTexture(int unit, int texture) {
        GlStateManager._activeTexture(unit);
        GL32C.glActiveTexture(unit);
        GlStateManager._bindTexture(texture);
        GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, texture);
    }

    private static void compositeActor(float frame) {
        if (compositeProgram == 0) {
            int vertex = compileShader(GL32C.GL_VERTEX_SHADER, """
                    #version 150
                    out vec2 uv;
                    void main() {
                        uv=vec2((gl_VertexID<<1)&2, gl_VertexID&2);
                        gl_Position=vec4(uv*2.-1.,0.,1.);
                    }
                    """);
            int fragment = compileShader(GL32C.GL_FRAGMENT_SHADER, """
                    #version 150
                    in vec2 uv;
                    out vec4 result;
                    uniform sampler2D actorColor;
                    uniform sampler2D actorDepth;
                    uniform float frame;
                    void main() {
                        vec4 pixel=texture(actorColor,uv);
                        if(pixel.a<=0.) discard;
                        gl_FragDepth=texture(actorDepth,uv).r;
                        result=vec4(pow(clamp(pixel.rgb/pixel.a,0.,1.),vec3(2.15))*pixel.a,pixel.a)
                            *(1.-smoothstep(1264.,1302.,frame));
                    }
                    """);
            compositeProgram = GL32C.glCreateProgram();
            GL32C.glAttachShader(compositeProgram, vertex);
            GL32C.glAttachShader(compositeProgram, fragment);
            GL32C.glLinkProgram(compositeProgram);
            GL32C.glDeleteShader(vertex);
            GL32C.glDeleteShader(fragment);
            if (GL32C.glGetProgrami(compositeProgram, GL32C.GL_LINK_STATUS) == GL32C.GL_FALSE) {
                throw new IllegalStateException(GL32C.glGetProgramInfoLog(compositeProgram));
            }
        }
        GL32C.glUseProgram(compositeProgram);
        GL32C.glUniform1f(GL32C.glGetUniformLocation(compositeProgram, "frame"), frame);
        GL32C.glActiveTexture(GL32C.GL_TEXTURE0);
        GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, actorTarget.getColorTextureId());
        GL32C.glUniform1i(GL32C.glGetUniformLocation(compositeProgram, "actorColor"), 0);
        GL32C.glActiveTexture(GL32C.GL_TEXTURE1);
        GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, actorTarget.getDepthTextureId());
        GL32C.glUniform1i(GL32C.glGetUniformLocation(compositeProgram, "actorDepth"), 1);
        GL32C.glEnable(GL32C.GL_BLEND);
        GL32C.glBlendFuncSeparate(GL32C.GL_ONE, GL32C.GL_ONE_MINUS_SRC_ALPHA, GL32C.GL_ONE, GL32C.GL_ONE_MINUS_SRC_ALPHA);
        GL32C.glEnable(GL32C.GL_DEPTH_TEST);
        GL32C.glDepthFunc(GL32C.GL_LEQUAL);
        GL32C.glDepthMask(true);
        GL32C.glDisable(GL32C.GL_CULL_FACE);
        GL32C.glDrawArrays(GL32C.GL_TRIANGLES, 0, 3);
    }

    private static int compileShader(int type, String source) {
        int shader = GL32C.glCreateShader(type);
        GL32C.glShaderSource(shader, source);
        GL32C.glCompileShader(shader);
        if (GL32C.glGetShaderi(shader, GL32C.GL_COMPILE_STATUS) == GL32C.GL_FALSE) {
            String message = GL32C.glGetShaderInfoLog(shader);
            GL32C.glDeleteShader(shader);
            throw new IllegalStateException(message);
        }
        return shader;
    }

}

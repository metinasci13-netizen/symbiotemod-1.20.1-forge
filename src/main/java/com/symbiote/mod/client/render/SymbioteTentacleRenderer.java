package com.symbiote.mod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.symbiote.mod.SymbioteMod;
import com.symbiote.mod.capability.SymbioteAction;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Procedural Cubic Bezier + Parallel-Transport Tentacle Renderer using PoseStack & VertexConsumer.
 * Mathematically mirrors the live 3D Three.js preview algorithm.
 */
public class SymbioteTentacleRenderer {
    private static final ResourceLocation TENTACLE_TEX =
        new ResourceLocation(SymbioteMod.MOD_ID, "textures/entity/symbiote_tentacle.png");

    private static final int SEGMENTS = 18;
    private static final int RADIAL = 6;

    // Reusable scratch vectors (Zero GC per frame)
    private static final Vector3f PT = new Vector3f();
    private static final Vector3f TAN = new Vector3f();
    private static final Vector3f PREV_TAN = new Vector3f();
    private static final Vector3f NORMAL = new Vector3f();
    private static final Vector3f BINORMAL = new Vector3f();
    private static final Vector3f ROT_AXIS = new Vector3f();
    private static final Quaternionf ROT_QUAT = new Quaternionf();
    private static final Vector3f FALLBACK_UP = new Vector3f(0, 1, 0);
    private static final Vector3f FALLBACK_RIGHT = new Vector3f(1, 0, 0);

    private static final float[] RING_X = new float[(SEGMENTS + 1) * RADIAL];
    private static final float[] RING_Y = new float[(SEGMENTS + 1) * RADIAL];
    private static final float[] RING_Z = new float[(SEGMENTS + 1) * RADIAL];
    private static final float[] RING_NX = new float[(SEGMENTS + 1) * RADIAL];
    private static final float[] RING_NY = new float[(SEGMENTS + 1) * RADIAL];
    private static final float[] RING_NZ = new float[(SEGMENTS + 1) * RADIAL];

    public static void render(
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        Map<String, Matrix4f> boneMatrices,
        SymbioteAnimatable animatable,
        float partialTick,
        int packedLight
    ) {
        SymbioteAction action = animatable.getAction();
        boolean symActive = animatable.isSymbioteActive();
        if (!symActive && action == SymbioteAction.NONE) {
            return;
        }

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entitySolid(TENTACLE_TEX));
        Matrix4f poseMat = poseStack.last().pose();
        Matrix3f normalMat = poseStack.last().normal();

        Vector3f rElbow = getBoneAnchor(boneMatrices, "right_elbow", -0.375F, 0.94F, 0.0F, new Vector3f(-0.375F, 0.94F, -0.04F));
        Vector3f lElbow = getBoneAnchor(boneMatrices, "left_elbow", 0.375F, 0.94F, 0.0F, new Vector3f(0.375F, 0.94F, -0.04F));
        Vector3f rFist = getBoneAnchor(boneMatrices, "right_elbow", -0.375F, 0.76F, 0.0F, new Vector3f(-0.375F, 0.76F, -0.05F));
        Vector3f lFist = getBoneAnchor(boneMatrices, "left_elbow", 0.375F, 0.76F, 0.0F, new Vector3f(0.375F, 0.76F, -0.05F));
        Vector3f chest = getBoneAnchor(boneMatrices, "torso", 0.0F, 1.25F, -0.14F, new Vector3f(0.0F, 1.25F, -0.14F));
        Vector3f backR = getBoneAnchor(boneMatrices, "torso", -0.16F, 1.38F, 0.14F, new Vector3f(-0.16F, 1.38F, 0.14F));
        Vector3f backL = getBoneAnchor(boneMatrices, "torso", 0.16F, 1.38F, 0.14F, new Vector3f(0.16F, 1.38F, 0.14F));

        float time = animatable.getAnimAgeTicks() * 0.05F;
        float tNorm = animatable.getActionProgress(partialTick);

        // 1. Dorsal idle tendrils when Symbiote Form is active (model faces -Z)
        if (symActive) {
            for (int i = 0; i < 4; i++) {
                boolean right = (i % 2 == 0);
                boolean upper = (i < 2);
                Vector3f root = right ? backR : backL;
                float side = right ? -1.0F : 1.0F;
                float swayX = Mth.sin(time * 2.5F + i * 1.5F) * 0.18F;
                float swayY = Mth.cos(time * 2.1F + i * 1.5F) * 0.15F;

                Vector3f tip = new Vector3f(
                    root.x + side * (upper ? 0.68F : 0.52F) + swayX,
                    root.y + (upper ? 0.65F : 0.15F) + swayY,
                    root.z + 0.55F
                );
                Vector3f c1 = new Vector3f(root).lerp(tip, 0.42F).add(0, 0.32F, 0.25F);
                Vector3f c2 = new Vector3f(root).lerp(tip, 0.76F).add(swayX * 0.4F, 0.12F, 0);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, root, c1, c2, tip, 0.044F, 1.0F, 0.04F, 7.0F, time * 4.5F + i);
            }
        }

        // 2. Combat Action Tentacles
        if (action == SymbioteAction.COMBO_1 && tNorm > 0.26F) {
            float k = Mth.sin(Math.min(1.0F, (tNorm - 0.26F) / 0.66F) * Mth.PI);
            for (int i = 0; i < 2; i++) {
                float sp = (i == 0 ? -0.2F : 0.2F);
                Vector3f tip = new Vector3f(rFist).add(sp * k, (i == 0 ? 0.12F : -0.1F) * k, -1.95F * k);
                Vector3f c1 = new Vector3f(rElbow).lerp(tip, 0.33F).add(sp * 1.3F, 0, 0);
                Vector3f c2 = new Vector3f(rElbow).lerp(tip, 0.72F).add(0, i == 0 ? 0.16F : -0.16F, 0);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, rElbow, c1, c2, tip, 0.055F * k, k, 0.065F, 10.0F, time * 18.0F + i * 2.0F);
            }
        } else if (action == SymbioteAction.COMBO_2 && tNorm > 0.25F) {
            float k = Mth.sin(Math.min(1.0F, (tNorm - 0.25F) / 0.68F) * Mth.PI);
            for (int i = 0; i < 3; i++) {
                float arc = (i - 1) * 0.25F;
                Vector3f tip = new Vector3f(lFist).add((-0.32F + arc) * k, arc * 0.45F, -1.9F * k);
                Vector3f c1 = new Vector3f(lElbow).lerp(tip, 0.35F).add(0.42F, 0, 0);
                Vector3f c2 = new Vector3f(lElbow).lerp(tip, 0.72F).add(-0.2F, 0, 0);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, lElbow, c1, c2, tip, 0.052F * k, k, 0.075F, 11.0F, time * 20.0F + i * 1.7F);
            }
        } else if (action == SymbioteAction.COMBO_3 && tNorm > 0.30F) {
            float k = Mth.sin(Math.min(1.0F, (tNorm - 0.30F) / 0.64F) * Mth.PI);
            Vector3f target = new Vector3f(0, 1.25F, -2.55F);
            for (int i = 0; i < 5; i++) {
                Vector3f origin = (i % 2 == 0) ? rElbow : lElbow;
                float fan = (i - 2) * 0.22F;
                Vector3f tip = new Vector3f(target).add(fan, ((i % 3) - 1) * 0.22F, 0);
                Vector3f c1 = new Vector3f(origin).lerp(tip, 0.35F).add(fan * 1.4F, 0.28F, 0);
                Vector3f c2 = new Vector3f(origin).lerp(tip, 0.72F);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, origin, c1, c2, tip, 0.068F * k, k, 0.075F, 12.0F, time * 22.0F + i);
            }
        } else if (action == SymbioteAction.STRIKE && tNorm > 0.22F) {
            float k = Mth.sin(Math.min(1.0F, (tNorm - 0.22F) / 0.72F) * Mth.PI);
            Vector3f[] origins = {rElbow, lElbow, rFist, lFist, chest, chest, backR, backL};
            for (int i = 0; i < origins.length; i++) {
                float ang = (i / (float) origins.length) * Mth.TWO_PI;
                Vector3f tip = new Vector3f(Mth.cos(ang) * 0.42F * k, 1.2F + Mth.sin(ang) * 0.42F * k, -3.4F * k);
                Vector3f c1 = new Vector3f(origins[i]).lerp(tip, 0.3F).add(Mth.cos(ang) * 0.55F, Mth.sin(ang) * 0.45F, 0);
                Vector3f c2 = new Vector3f(origins[i]).lerp(tip, 0.72F);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, origins[i], c1, c2, tip, 0.062F * Math.min(1, k * 1.4F), Math.min(1, k * 1.35F), 0.055F, 13.0F, time * 24.0F + i);
            }
        } else if (action == SymbioteAction.GRAB && tNorm < 0.88F) {
            float ext = tNorm < 0.25F ? tNorm / 0.25F : (tNorm > 0.72F ? 1.0F - (tNorm - 0.72F) / 0.16F : 1.0F);
            float liftY = tNorm > 0.25F && tNorm < 0.68F ? Mth.lerp(Math.min(1.0F, (tNorm - 0.25F) / 0.25F), 1.1F, 2.75F) : 1.1F;
            Vector3f target = new Vector3f(0, liftY, -2.5F);
            for (int i = 0; i < 3; i++) {
                Vector3f tip = new Vector3f(target).add(Mth.cos(i + time * 6.0F) * 0.22F, (i - 1) * 0.16F, Mth.sin(i + time * 6.0F) * 0.2F);
                Vector3f c1 = new Vector3f(rFist).lerp(tip, 0.35F).add((i - 1) * 0.32F, 0.26F, 0);
                Vector3f c2 = new Vector3f(rFist).lerp(tip, 0.75F);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, rFist, c1, c2, tip, i == 1 ? 0.072F : 0.046F, Mth.clamp(ext, 0.05F, 1.0F), 0.04F, 9.0F, time * 14.0F + i * 2.0F);
            }
        } else if (action == SymbioteAction.SLAM && tNorm >= 0.56F) {
            float k = Mth.sin(Math.min(1.0F, (tNorm - 0.56F) / 0.44F) * Mth.PI);
            for (int i = 0; i < 8; i++) {
                float th = (i / 8.0F) * Mth.TWO_PI + 0.2F;
                Vector3f p0 = new Vector3f(Mth.cos(th) * 0.55F, 0.0F, -0.5F + Mth.sin(th) * 0.55F);
                Vector3f p3 = new Vector3f(Mth.cos(th) * 2.4F, 1.45F * k + (i % 2) * 0.45F, -0.5F + Mth.sin(th) * 2.4F);
                Vector3f c1 = new Vector3f(p0).lerp(p3, 0.3F).add(0, 0.85F * k, 0);
                Vector3f c2 = new Vector3f(p0).lerp(p3, 0.7F).add(0, 0.4F * k, 0);
                emitBezierTentacle(consumer, poseMat, normalMat, packedLight, p0, c1, c2, p3, 0.11F * k, Math.min(1.0F, k * 1.4F), 0.05F, 8.0F, time * 10.0F + i);
            }
        }
    }

    private static Vector3f getBoneAnchor(
        Map<String, Matrix4f> boneMatrices,
        String boneName,
        float fx,
        float fy,
        float fz,
        Vector3f modelPoint
    ) {
        Matrix4f mat = boneMatrices.get(boneName);
        if (mat != null) {
            Vector3f v = new Vector3f(modelPoint);
            mat.transformPosition(v);
            return v;
        }
        return new Vector3f(fx, fy, fz);
    }

    private static void emitBezierTentacle(
        VertexConsumer consumer,
        Matrix4f poseMat,
        Matrix3f normalMat,
        int packedLight,
        Vector3f p0,
        Vector3f p1,
        Vector3f p2,
        Vector3f p3,
        float baseRadius,
        float progress,
        float waveAmp,
        float waveFreq,
        float wavePhase
    ) {
        float prog = Mth.clamp(progress, 0.01F, 1.0F);
        for (int s = 0; s <= SEGMENTS; s++) {
            float uRaw = s / (float) SEGMENTS;
            float u = uRaw * prog;
            float omt = 1.0F - u;

            float b0 = omt * omt * omt;
            float b1 = 3.0F * omt * omt * u;
            float b2 = 3.0F * omt * u * u;
            float b3 = u * u * u;

            PT.set(
                b0 * p0.x + b1 * p1.x + b2 * p2.x + b3 * p3.x,
                b0 * p0.y + b1 * p1.y + b2 * p2.y + b3 * p3.y,
                b0 * p0.z + b1 * p1.z + b2 * p2.z + b3 * p3.z
            );

            float d0 = 3.0F * omt * omt;
            float d1 = 6.0F * omt * u;
            float d2 = 3.0F * u * u;

            TAN.set(
                d0 * (p1.x - p0.x) + d1 * (p2.x - p1.x) + d2 * (p3.x - p2.x),
                d0 * (p1.y - p0.y) + d1 * (p2.y - p1.y) + d2 * (p3.y - p2.y),
                d0 * (p1.z - p0.z) + d1 * (p2.z - p1.z) + d2 * (p3.z - p2.z)
            );
            if (TAN.lengthSquared() < 1e-7F) {
                TAN.set(p3).sub(p0);
            }
            if (TAN.lengthSquared() < 1e-7F) {
                TAN.set(0, 0, -1);
            } else {
                TAN.normalize();
            }

            if (s == 0) {
                Vector3f ref = Math.abs(TAN.y) > 0.92F ? FALLBACK_RIGHT : FALLBACK_UP;
                BINORMAL.set(TAN).cross(ref).normalize();
                NORMAL.set(BINORMAL).cross(TAN).normalize();
            } else {
                ROT_AXIS.set(PREV_TAN).cross(TAN);
                float sinA = ROT_AXIS.length();
                if (sinA > 1e-5F) {
                    ROT_AXIS.div(sinA);
                    float angle = (float) Math.acos(Mth.clamp(PREV_TAN.dot(TAN), -1.0F, 1.0F));
                    ROT_QUAT.fromAxisAngleRad(ROT_AXIS, angle);
                    NORMAL.rotate(ROT_QUAT).normalize();
                }
                BINORMAL.set(TAN).cross(NORMAL).normalize();
            }
            PREV_TAN.set(TAN);

            float env = Mth.sin(uRaw * Mth.PI) * (0.35F + 0.65F * uRaw);
            PT.fma(Mth.sin(uRaw * waveFreq - wavePhase) * waveAmp * env, NORMAL);
            PT.fma(Mth.cos(uRaw * waveFreq * 0.85F - wavePhase * 1.3F) * waveAmp * 0.55F * env, BINORMAL);

            float rad = Math.max(0.006F, baseRadius * (float) Math.pow(1.0F - uRaw, 0.72) * (1.0F + 0.15F * Mth.sin(uRaw * 16.0F - wavePhase)));
            int baseIdx = s * RADIAL;
            for (int r = 0; r < RADIAL; r++) {
                float theta = (r / (float) RADIAL) * Mth.TWO_PI;
                float cosT = Mth.cos(theta);
                float sinT = Mth.sin(theta);
                float nx = NORMAL.x * cosT + BINORMAL.x * sinT;
                float ny = NORMAL.y * cosT + BINORMAL.y * sinT;
                float nz = NORMAL.z * cosT + BINORMAL.z * sinT;

                int idx = baseIdx + r;
                RING_X[idx] = PT.x + nx * rad;
                RING_Y[idx] = PT.y + ny * rad;
                RING_Z[idx] = PT.z + nz * rad;
                RING_NX[idx] = nx;
                RING_NY[idx] = ny;
                RING_NZ[idx] = nz;
            }
        }

        // Emit QUADS to VertexConsumer
        for (int s = 0; s < SEGMENTS; s++) {
            int r0 = s * RADIAL;
            int r1 = (s + 1) * RADIAL;
            float v0 = s / (float) SEGMENTS;
            float v1 = (s + 1) / (float) SEGMENTS;
            for (int r = 0; r < RADIAL; r++) {
                int rn = (r + 1) % RADIAL;
                int a = r0 + r;
                int b = r0 + rn;
                int c = r1 + r;
                int d = r1 + rn;
                float u0 = r / (float) RADIAL;
                float u1 = (r + 1) / (float) RADIAL;

                emitVertex(consumer, poseMat, normalMat, packedLight, a, u0, v0);
                emitVertex(consumer, poseMat, normalMat, packedLight, c, u0, v1);
                emitVertex(consumer, poseMat, normalMat, packedLight, d, u1, v1);
                emitVertex(consumer, poseMat, normalMat, packedLight, b, u1, v0);
            }
        }
    }

    private static void emitVertex(
        VertexConsumer consumer,
        Matrix4f poseMat,
        Matrix3f normalMat,
        int packedLight,
        int idx,
        float u,
        float v
    ) {
        consumer.vertex(poseMat, RING_X[idx], RING_Y[idx], RING_Z[idx])
            .color(20, 22, 28, 255)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(packedLight)
            .normal(normalMat, RING_NX[idx], RING_NY[idx], RING_NZ[idx])
            .endVertex();
    }
}

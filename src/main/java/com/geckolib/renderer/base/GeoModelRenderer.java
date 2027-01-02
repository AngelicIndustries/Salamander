package com.geckolib.renderer.base;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.client.Minecraft;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ModelPose;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVector;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;

import cpw.mods.fml.common.FMLCommonHandler;

/** CPU-side hierarchical model transformation and vertex emission. */
public final class GeoModelRenderer {

    private static final float MODEL_SCALE = 1 / 16f;
    private static final float NORMAL_EPSILON = 1.0E-8f;
    // Created on first use: a static initializer would need LWJGL, which dedicated servers and tests lack
    private static FloatBuffer modelView;

    private GeoModelRenderer() {}

    public static void render(BakedGeoModel model, ModelPose pose, GeoVertexConsumer consumer, float red, float green,
        float blue, float alpha) {
        render(model, pose, bone -> true, consumer, red, green, blue, alpha);
    }

    /** Emits only geometry belonging to bones accepted by {@code boneFilter}. */
    public static void render(BakedGeoModel model, ModelPose pose, Predicate<GeoBone> boneFilter,
        GeoVertexConsumer consumer, float red, float green, float blue, float alpha) {
        if (pose.model() != model) throw new IllegalArgumentException("Model pose belongs to a different baked model");

        Matrix4f view = currentModelView();
        boolean cutout = view != null && alpha == 1
            && GL11.glIsEnabled(GL11.GL_ALPHA_TEST)
            && !GL11.glIsEnabled(GL11.GL_CULL_FACE)
            && !GL11.glIsEnabled(GL11.GL_BLEND);

        Pass pass = new Pass(view, cutout, boneFilter, consumer, red, green, blue, alpha);
        Matrix4f root = new Matrix4f();

        for (GeoBone bone : model.topLevelBones()) {
            pass.renderBone(bone, pose, root, 0);
        }
    }

    /** The OpenGL modelview the vertices are drawn with, or null off the render thread, as on servers and in tests. */
    private static Matrix4f currentModelView() {
        if (!onRenderThread()) return null;
        try {
            if (modelView == null) modelView = BufferUtils.createFloatBuffer(16);
            modelView.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelView);
            return new Matrix4f(modelView);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /**
     * Only the client's main thread has a GL context. LWJGL 3 aborts the JVM when another thread calls GL, as the
     * integrated server would when a mod poses a model for collisions.
     */
    private static boolean onRenderThread() {
        try {
            return FMLCommonHandler.instance()
                .getSide()
                .isClient()
                && Minecraft.getMinecraft()
                    .func_152345_ab();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    public static GeoRenderTransforms captureTransforms(BakedGeoModel model, ModelPose pose) {
        return captureTransforms(model, pose, new Matrix4f());
    }

    /** Captures animated bone and locator matrices without mutating the baked model or pose. */
    public static GeoRenderTransforms captureTransforms(BakedGeoModel model, ModelPose pose,
        Matrix4f renderRootMatrix) {
        if (pose.model() != model) throw new IllegalArgumentException("Model pose belongs to a different baked model");

        Map<String, GeoRenderTransform> bones = new LinkedHashMap<>();
        Map<String, GeoRenderTransform> locators = new LinkedHashMap<>();

        for (GeoBone bone : model.topLevelBones()) {
            captureBoneTransforms(bone, pose, new Matrix4f(), renderRootMatrix, bones, locators);
        }

        return new GeoRenderTransforms(bones, locators);
    }

    private static void captureBoneTransforms(GeoBone bone, ModelPose pose, Matrix4f parentMatrix,
        Matrix4f renderRootMatrix, Map<String, GeoRenderTransform> bones, Map<String, GeoRenderTransform> locators) {
        BoneSnapshot snapshot = pose.get(bone);
        Matrix4f pivotMatrix = new Matrix4f(parentMatrix);

        transformToBonePivot(pivotMatrix, bone, snapshot);

        Matrix4f geometryMatrix = new Matrix4f(pivotMatrix)
            .translate(-bone.pivotX() * MODEL_SCALE, -bone.pivotY() * MODEL_SCALE, -bone.pivotZ() * MODEL_SCALE);
        bones.put(
            bone.name(),
            new GeoRenderTransform(pivotMatrix, geometryMatrix, new Matrix4f(renderRootMatrix).mul(pivotMatrix)));

        for (GeoLocator locator : bone.locators()) {
            Matrix4f locatorMatrix = new Matrix4f(geometryMatrix)
                .translate(
                    locator.offsetX() * MODEL_SCALE,
                    locator.offsetY() * MODEL_SCALE,
                    locator.offsetZ() * MODEL_SCALE)
                .rotateZ(locator.rotZ())
                .rotateY(locator.rotY())
                .rotateX(locator.rotX());

            locators.put(
                locator.name(),
                new GeoRenderTransform(
                    locatorMatrix,
                    locatorMatrix,
                    new Matrix4f(renderRootMatrix).mul(locatorMatrix)));
        }

        for (GeoBone child : bone.children()) {
            captureBoneTransforms(child, pose, geometryMatrix, renderRootMatrix, bones, locators);
        }
    }

    private static void transformBone(Matrix4f matrix, GeoBone bone, BoneSnapshot snapshot) {
        transformToBonePivot(matrix, bone, snapshot);
        matrix.translate(-bone.pivotX() * MODEL_SCALE, -bone.pivotY() * MODEL_SCALE, -bone.pivotZ() * MODEL_SCALE);
    }

    private static void transformToBonePivot(Matrix4f matrix, GeoBone bone, BoneSnapshot snapshot) {
        matrix.translate(
            -snapshot.getTranslateX() * MODEL_SCALE,
            snapshot.getTranslateY() * MODEL_SCALE,
            snapshot.getTranslateZ() * MODEL_SCALE);
        matrix.translate(bone.pivotX() * MODEL_SCALE, bone.pivotY() * MODEL_SCALE, bone.pivotZ() * MODEL_SCALE);
        matrix.rotateZ(bone.baseRotZ() + snapshot.getRotZ());
        matrix.rotateY(bone.baseRotY() + snapshot.getRotY());
        matrix.rotateX(bone.baseRotX() + snapshot.getRotX());
        if (snapshot.hasAdditionalRotation()) matrix.rotate(snapshot.getAdditionalRotation(new Quaternionf()));
        matrix.scale(snapshot.getScaleX(), snapshot.getScaleY(), snapshot.getScaleZ());
    }

    private static int matchingCorner(GeoQuad quad, GeoVertex v) {
        GeoVertex[] vertices = quad.vertices();
        for (int i = 0; i < vertices.length; i++) {
            GeoVertex point = vertices[i];
            if (point.posX() == v.posX() && point.posY() == v.posY() && point.posZ() == v.posZ()) return i;
        }
        return -1;
    }

    private static void fixFlatCubeNormal(GeoCube cube, Vector3f normal) {
        GeoVector size = cube.size();

        if (normal.x < 0 && (size.y() == 0 || size.z() == 0)) normal.x *= -1;

        if (normal.y < 0 && (size.x() == 0 || size.z() == 0)) normal.y *= -1;

        if (normal.z < 0 && (size.x() == 0 || size.y() == 0)) normal.z *= -1;
    }

    /** One render call's inputs and scratch values. Not shared: models are also posed off the render thread. */
    static final class Pass {

        private final Matrix4f view;
        private final boolean cutout;
        private final Predicate<GeoBone> boneFilter;
        private final GeoVertexConsumer consumer;
        private final float red;
        private final float green;
        private final float blue;
        private final float alpha;
        /** One matrix per depth of the bone hierarchy. */
        private final List<Matrix4f> boneMatrices = new ArrayList<>();
        private final Matrix4f cubeMatrix = new Matrix4f();
        private final Matrix3f normalMatrix = new Matrix3f();
        private final Matrix4f eye = new Matrix4f();
        private final Matrix3f eyeNormals = new Matrix3f();
        private final Vector3f normal = new Vector3f();
        private final Vector4f position = new Vector4f();
        private final Vector3f facing = new Vector3f();
        private final Vector4f corner = new Vector4f();

        Pass(Matrix4f view, boolean cutout, Predicate<GeoBone> boneFilter, GeoVertexConsumer consumer, float red,
            float green, float blue, float alpha) {
            this.view = view;
            this.cutout = cutout;
            this.boneFilter = boneFilter;
            this.consumer = consumer;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
        }

        private void renderBone(GeoBone bone, ModelPose pose, Matrix4f parentMatrix, int depth) {
            if (depth == boneMatrices.size()) boneMatrices.add(new Matrix4f());

            BoneSnapshot snapshot = pose.get(bone);
            Matrix4f boneMatrix = boneMatrices.get(depth)
                .set(parentMatrix);

            transformBone(boneMatrix, bone, snapshot);

            if (boneFilter.test(bone) && !snapshot.isHidden() && bone instanceof CuboidGeoBone) {
                for (GeoCube cube : ((CuboidGeoBone) bone).cubes()) {
                    renderCube(cube, boneMatrix);
                }
            }

            if (!snapshot.areChildrenHidden()) {
                for (GeoBone child : bone.children()) {
                    renderBone(child, pose, boneMatrix, depth + 1);
                }
            }
        }

        void renderCube(GeoCube cube, Matrix4f boneMatrix) {
            GeoVector pivot = cube.pivot();
            GeoVector rotation = cube.rotation();

            cubeMatrix.set(boneMatrix);
            if (rotation.x() != 0 || rotation.y() != 0 || rotation.z() != 0) cubeMatrix
                .translate(
                    (float) pivot.x() * MODEL_SCALE,
                    (float) pivot.y() * MODEL_SCALE,
                    (float) pivot.z() * MODEL_SCALE)
                .rotateZ((float) rotation.z())
                .rotateY((float) rotation.y())
                .rotateX((float) rotation.x())
                .translate(
                    (float) -pivot.x() * MODEL_SCALE,
                    (float) -pivot.y() * MODEL_SCALE,
                    (float) -pivot.z() * MODEL_SCALE);

            normalMatrix.set(cubeMatrix);

            if (Math.abs(normalMatrix.determinant()) > NORMAL_EPSILON) normalMatrix.normal();
            else normalMatrix.identity();

            // Opposite sides of a plane can have different art, or paint on just one side.
            boolean oneSided = false;
            GeoVector size = cube.size();
            if (view != null && (size.x() == 0 || size.y() == 0 || size.z() == 0)) {
                view.mul(cubeMatrix, eye);
                eyeNormals.set(eye);
                oneSided = Math.abs(eyeNormals.determinant()) > NORMAL_EPSILON;
                if (oneSided) eyeNormals.normal();
            }

            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;

                GeoQuad reverse = null;
                boolean flip = false;
                if (oneSided) {
                    GeoVertex first = quad.vertices()[0];
                    facing.set(quad.normalX(), quad.normalY(), quad.normalZ());
                    eyeNormals.transform(facing);
                    corner.set(first.posX(), first.posY(), first.posZ(), 1);
                    eye.transform(corner);
                    // The camera sits at the eye-space origin
                    boolean away = facing.x * corner.x + facing.y * corner.y + facing.z * corner.z > 0;
                    if (cutout) {
                        for (GeoQuad other : cube.quads()) {
                            if (other != null && other != quad) {
                                reverse = other;
                                break;
                            }
                        }
                    }
                    if (away && (!cutout || reverse != null)) continue;
                    flip = away; // A single explicit UV face also shows from behind.
                }

                normal.set(quad.normalX(), quad.normalY(), quad.normalZ());
                if (flip) normal.negate();
                normalMatrix.transform(normal);
                fixFlatCubeNormal(cube, normal);

                if (normal.lengthSquared() > NORMAL_EPSILON) normal.normalize();

                // Draw the reverse UVs underneath. Alpha testing leaves them visible only through holes in
                // the front. Identical corner order and lighting keep both passes at exactly the same depth
                // with the same triangulation, even when the tessellator splits quads. Never blend twice.
                if (reverse != null) {
                    int start = matchingCorner(reverse, quad.vertices()[0]);
                    // Inflated planes have separated faces, so their corners do not coincide.
                    if (start >= 0) emit(reverse, start);
                }
                emit(quad, -1);
            }
        }

        private void emit(GeoQuad quad, int reverseStart) {
            GeoVertex[] vertices = quad.vertices();
            for (int i = 0; i < vertices.length; i++) {
                // The opposite face winds backwards from its matching corner.
                GeoVertex vertex = vertices[reverseStart < 0 ? i : (reverseStart - i) & 3];
                position.set(vertex.posX(), vertex.posY(), vertex.posZ(), 1);
                cubeMatrix.transform(position);
                consumer.addVertex(
                    position.x,
                    position.y,
                    position.z,
                    vertex.texU(),
                    vertex.texV(),
                    normal.x,
                    normal.y,
                    normal.z,
                    red,
                    green,
                    blue,
                    alpha);
            }
        }
    }
}

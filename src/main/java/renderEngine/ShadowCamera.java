package renderEngine;

import scene.Camera;
import scene.CameraSystem;
import scene.Mat4;
import scene.Vec3;

/** Builds directional shadow projections fitted to the active camera frustum. */
final class ShadowCamera {

    private static final Vec3 WORLD_UP = new Vec3(0, 1, 0);

    private ShadowCamera() {
    }

    static Mat4 directional(CameraSystem.ResolvedCamera camera, float aspect,
                            Vec3 lightDirection, int shadowMapSize) {
        Vec3 eye = cameraPosition(camera.view());
        float[] view = camera.view().toArray();
        Vec3 right = new Vec3(view[0], view[4], view[8]).normalised();
        Vec3 up = new Vec3(view[1], view[5], view[9]).normalised();
        Vec3 forward = new Vec3(-view[2], -view[6], -view[10]).normalised();
        Vec3 direction = nonZero(lightDirection, new Vec3(0, -1, 0));
        Vec3[] corners = frustumCorners(camera.camera(), aspect, eye, right, up, forward);
        Vec3 center = Vec3.ZERO;
        for (Vec3 corner : corners) {
            center = center.add(corner);
        }
        center = new Vec3(center.x() / corners.length, center.y() / corners.length, center.z() / corners.length);

        float radius = 0;
        for (Vec3 corner : corners) {
            Vec3 delta = corner.subtract(center);
            radius = Math.max(radius, (float) Math.sqrt(delta.dot(delta)));
        }
        Vec3 lightUp = Math.abs(direction.dot(WORLD_UP)) > 0.98f ? new Vec3(1, 0, 0) : WORLD_UP;
        Vec3 lightEye = center.subtract(direction.multiply(radius + 5.0f));
        Mat4 lightView = Mat4.lookAt(lightEye, center, lightUp);

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minDepth = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxDepth = Float.NEGATIVE_INFINITY;
        for (Vec3 corner : corners) {
            Vec3 lightSpace = lightView.transformPoint(corner);
            minX = Math.min(minX, lightSpace.x());
            minY = Math.min(minY, lightSpace.y());
            maxX = Math.max(maxX, lightSpace.x());
            maxY = Math.max(maxY, lightSpace.y());
            float depth = -lightSpace.z();
            minDepth = Math.min(minDepth, depth);
            maxDepth = Math.max(maxDepth, depth);
        }
        float xyPadding = Math.max(0.05f, radius * 0.02f);
        float width = maxX - minX + xyPadding * 2;
        float height = maxY - minY + xyPadding * 2;
        float texelX = width / shadowMapSize;
        float texelY = height / shadowMapSize;
        float centerX = Math.round(((minX + maxX) * 0.5f) / texelX) * texelX;
        float centerY = Math.round(((minY + maxY) * 0.5f) / texelY) * texelY;
        float near = Math.max(0.01f, minDepth - 1.0f);
        float far = Math.max(near + 0.1f, maxDepth + 1.0f);
        Mat4 projection = Mat4.orthographicBounds(
                centerX - width * 0.5f, centerX + width * 0.5f,
                centerY - height * 0.5f, centerY + height * 0.5f,
                near, far);
        return projection.multiply(lightView);
    }

    static Mat4 spot(Vec3 position, Vec3 direction, float outerConeDegrees, float range) {
        Vec3 forward = nonZero(direction, new Vec3(0, 0, -1));
        Vec3 up = Math.abs(forward.dot(WORLD_UP)) > 0.98f ? new Vec3(1, 0, 0) : WORLD_UP;
        Mat4 view = Mat4.lookAt(position, position.add(forward), up);
        float near = Math.max(0.001f, Math.min(0.05f, range * 0.01f));
        Mat4 projection = Mat4.perspective(outerConeDegrees * 2.0f, 1.0f, near, range);
        return projection.multiply(view);
    }

    private static Vec3[] frustumCorners(Camera camera, float aspect, Vec3 eye,
                                         Vec3 right, Vec3 up, Vec3 forward) {
        float nearHalfHeight;
        float farHalfHeight;
        if (camera.projection() == Camera.Projection.PERSPECTIVE) {
            float tangent = (float) Math.tan(Math.toRadians(camera.fovDegrees()) * 0.5);
            nearHalfHeight = tangent * camera.near();
            farHalfHeight = tangent * camera.far();
        } else {
            nearHalfHeight = camera.orthoHalfHeight();
            farHalfHeight = camera.orthoHalfHeight();
        }
        Vec3[] corners = new Vec3[8];
        int index = 0;
        float[] distances = {camera.near(), camera.far()};
        for (int plane = 0; plane < distances.length; plane++) {
            float distance = distances[plane];
            float halfHeight = plane == 0 ? nearHalfHeight : farHalfHeight;
            float halfWidth = halfHeight * aspect;
            Vec3 center = eye.add(forward.multiply(distance));
            for (int ySign : new int[]{-1, 1}) {
                for (int xSign : new int[]{-1, 1}) {
                    corners[index++] = center
                            .add(right.multiply(xSign * halfWidth))
                            .add(up.multiply(ySign * halfHeight));
                }
            }
        }
        return corners;
    }

    private static Vec3 cameraPosition(Mat4 view) {
        float[] m = view.toArray();
        return new Vec3(
                -(m[0] * m[12] + m[1] * m[13] + m[2] * m[14]),
                -(m[4] * m[12] + m[5] * m[13] + m[6] * m[14]),
                -(m[8] * m[12] + m[9] * m[13] + m[10] * m[14]));
    }

    private static Vec3 nonZero(Vec3 vector, Vec3 fallback) {
        return vector.dot(vector) < 1e-8f ? fallback : vector.normalised();
    }
}

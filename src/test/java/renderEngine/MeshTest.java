package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import core.render.RenderBackend.MeshData;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the primitive meshes — vertex counts, bounds,
 * normals, UVs, and winding. The winding check is the important
 * one: for every triangle, the geometric face normal (from the
 * positions) must agree with the vertex normals, or the triangle
 * faces inwards and the depth test / back-face culling hides it.
 * No GL context; the meshes are pure data.
 */
@Tag("unit")
class MeshTest {

    private static final float EPSILON = 1e-5f;

    @Test
    void triangleHasThreeVerticesAndUnitBounds() {
        Mesh mesh = Mesh.triangle();
        assertEquals(3, mesh.vertexCount());
        assertEquals(3, mesh.indexCount());
        assertEquals(new Vec3(-0.5f, -0.5f, 0), mesh.bounds().min());
        assertEquals(new Vec3(0.5f, 0.5f, 0), mesh.bounds().max());
        assertAllNormalsUnit(mesh);
        assertAllUvsInRange(mesh);
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void quadHasFourVerticesAndSixIndices() {
        Mesh mesh = Mesh.quad();
        assertEquals(4, mesh.vertexCount());
        assertEquals(6, mesh.indexCount());
        assertEquals(new Vec3(-0.5f, -0.5f, 0), mesh.bounds().min());
        assertEquals(new Vec3(0.5f, 0.5f, 0), mesh.bounds().max());
        assertAllNormalsUnit(mesh);
        assertAllUvsInRange(mesh);
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void cubeHasTwentyFourVerticesAndUnitBounds() {
        Mesh mesh = Mesh.cube();
        assertEquals(24, mesh.vertexCount());
        assertEquals(36, mesh.indexCount());
        assertEquals(new Vec3(-0.5f, -0.5f, -0.5f), mesh.bounds().min());
        assertEquals(new Vec3(0.5f, 0.5f, 0.5f), mesh.bounds().max());
        assertAllNormalsUnit(mesh);
        assertAllUvsInRange(mesh);
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void planeLiesInXzFacingUp() {
        Mesh mesh = Mesh.plane();
        assertEquals(4, mesh.vertexCount());
        assertEquals(6, mesh.indexCount());
        assertEquals(new Vec3(-0.5f, 0, -0.5f), mesh.bounds().min());
        assertEquals(new Vec3(0.5f, 0, 0.5f), mesh.bounds().max());
        // Every normal points straight up.
        MeshData data = mesh.data();
        for (int i = 0; i < data.normals().length; i += 3) {
            assertEquals(0, data.normals()[i], EPSILON);
            assertEquals(1, data.normals()[i + 1], EPSILON);
            assertEquals(0, data.normals()[i + 2], EPSILON);
        }
        assertAllUvsInRange(mesh);
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void planeSegmentsDivideTheGrid() {
        Mesh mesh = Mesh.plane(4);
        assertEquals(25, mesh.vertexCount());
        assertEquals(4 * 4 * 6, mesh.indexCount());
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void sphereHasTheExpectedCountsAndOutwardNormals() {
        Mesh mesh = Mesh.sphere();
        // 2 poles + 15 rings of 33 vertices; top fan + 14 bands + bottom fan.
        assertEquals(2 + 15 * 33, mesh.vertexCount());
        assertEquals(32 * 3 + 14 * 32 * 6 + 32 * 3, mesh.indexCount());
        assertEquals(new Vec3(-0.5f, -0.5f, -0.5f), mesh.bounds().min());
        assertEquals(new Vec3(0.5f, 0.5f, 0.5f), mesh.bounds().max());
        assertAllNormalsUnit(mesh);
        assertAllUvsInRange(mesh);
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void cylinderHasSideAndCaps() {
        Mesh mesh = Mesh.cylinder();
        // Side wall (33 x 2 vertices) + top centre + top ring (33) + bottom centre + bottom ring (33).
        assertEquals(33 * 2 + 1 + 33 + 1 + 33, mesh.vertexCount());
        // Side (32 x 2 triangles) + top fan (32) + bottom fan (32).
        assertEquals(32 * 12, mesh.indexCount());
        assertEquals(new Vec3(-0.5f, -0.5f, -0.5f), mesh.bounds().min());
        assertEquals(new Vec3(0.5f, 0.5f, 0.5f), mesh.bounds().max());
        assertAllNormalsUnit(mesh);
        assertAllUvsInRange(mesh);
        assertWindingMatchesNormals(mesh);
    }

    @Test
    void invalidSegmentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Mesh.plane(0));
        assertThrows(IllegalArgumentException.class, () -> Mesh.sphere(2, 16));
        assertThrows(IllegalArgumentException.class, () -> Mesh.sphere(32, 2));
        assertThrows(IllegalArgumentException.class, () -> Mesh.cylinder(2));
    }

    @Test
    void boundsCentreAndSizeAreDerivedFromMinAndMax() {
        Mesh.Bounds bounds = Mesh.cube().bounds();
        assertEquals(new Vec3(0, 0, 0), bounds.center());
        assertEquals(new Vec3(1, 1, 1), bounds.size());
    }

    private void assertAllNormalsUnit(Mesh mesh) {
        float[] normals = mesh.data().normals();
        for (int i = 0; i < normals.length; i += 3) {
            float length = (float) Math.sqrt(
                    normals[i] * normals[i] + normals[i + 1] * normals[i + 1] + normals[i + 2] * normals[i + 2]);
            assertEquals(1.0f, length, 1e-4f, "Normal at vertex " + (i / 3) + " is not unit length");
        }
    }

    private void assertAllUvsInRange(Mesh mesh) {
        for (float uv : mesh.data().uvs()) {
            assertTrue(uv >= -EPSILON && uv <= 1 + EPSILON, "UV out of 0..1: " + uv);
        }
    }

    /**
     * For every triangle, the geometric face normal (from the
     * positions, by the right-hand rule) must point the same way
     * as the vertex normals — a negative dot means the triangle
     * is wound backwards and faces inwards.
     */
    private void assertWindingMatchesNormals(Mesh mesh) {
        MeshData data = mesh.data();
        float[] positions = data.positions();
        float[] normals = data.normals();
        int[] indices = data.indices();
        for (int t = 0; t < indices.length; t += 3) {
            Vec3 a = vertex(positions, indices[t]);
            Vec3 b = vertex(positions, indices[t + 1]);
            Vec3 c = vertex(positions, indices[t + 2]);
            Vec3 geometric = b.subtract(a).cross(c.subtract(a)).normalised();
            Vec3 vertexNormal = vertex(normals, indices[t])
                    .add(vertex(normals, indices[t + 1]))
                    .add(vertex(normals, indices[t + 2]))
                    .normalised();
            float dot = geometric.dot(vertexNormal);
            assertTrue(dot > 0.9f, "Triangle " + (t / 3) + " is wound backwards (dot " + dot + ")");
        }
    }

    private Vec3 vertex(float[] array, int index) {
        return new Vec3(array[index * 3], array[index * 3 + 1], array[index * 3 + 2]);
    }
}

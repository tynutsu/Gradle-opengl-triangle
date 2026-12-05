package renderEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import core.render.RenderBackend.MeshData;
import scene.Vec3;

/**
 * A mesh: vertex positions, normals and UVs, plus indices
 * (Chapter 03 §3.3). Every primitive is built to fit inside a
 * unit cube centred on the origin — a sphere is 1 metre across,
 * a cube is 1 metre on a side — so a scene scales them with the
 * entity's {@link scene.Transform} instead of each primitive
 * having its own size convention.
 *
 * <p>Normals and UVs are mandatory: a mesh without normals
 * cannot be lit, and a mesh without UVs cannot be textured.
 * The backend's {@link MeshData} enforces the array lengths;
 * this class enforces that the arrays are present at all.</p>
 *
 * <p>The axis-aligned bounds are computed from the positions at
 * construction and cached — the renderer uses them for the
 * calibration scene and (from Issue 09) for frustum culling.
 * A bounds check is cheaper than a draw that misses the screen.</p>
 */
public final class Mesh {

    /** The axis-aligned bounding box of a mesh, in its local space. */
    public record Bounds(Vec3 min, Vec3 max) {
        public Bounds {
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
        }

        /** The centre of the box. */
        public Vec3 center() {
            return new Vec3((min.x() + max.x()) / 2, (min.y() + max.y()) / 2, (min.z() + max.z()) / 2);
        }

        /** The size of the box on each axis. */
        public Vec3 size() {
            return new Vec3(max.x() - min.x(), max.y() - min.y(), max.z() - min.z());
        }
    }

    private final MeshData data;
    private final Bounds bounds;

    /**
     * Builds a mesh from raw arrays. Positions, normals and UVs
     * must all be present and consistent — see {@link MeshData}.
     */
    public Mesh(float[] positions, float[] normals, float[] uvs, int[] indices) {
        this(new MeshData(positions, normals, uvs, indices));
    }

    /** Builds a mesh from backend mesh data. */
    public Mesh(MeshData data) {
        this.data = Objects.requireNonNull(data, "data");
        this.bounds = computeBounds(data.positions());
    }

    private static Bounds computeBounds(float[] positions) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < positions.length; i += 3) {
            minX = Math.min(minX, positions[i]);
            minY = Math.min(minY, positions[i + 1]);
            minZ = Math.min(minZ, positions[i + 2]);
            maxX = Math.max(maxX, positions[i]);
            maxY = Math.max(maxY, positions[i + 1]);
            maxZ = Math.max(maxZ, positions[i + 2]);
        }
        return new Bounds(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ));
    }

    /** The backend mesh data: positions, normals, UVs, indices. */
    public MeshData data() {
        return data;
    }

    /** The axis-aligned bounds of this mesh, in its local space. */
    public Bounds bounds() {
        return bounds;
    }

    /** The number of vertices. */
    public int vertexCount() {
        return data.positions().length / 3;
    }

    /** The number of indices (3 per triangle). */
    public int indexCount() {
        return data.indices().length;
    }

    /**
     * A triangle in the XY plane, facing +Z, 1 metre wide and
     * 1 metre tall, centred on the origin. The Phase 1 triangle
     * was 1.32 metres wide in NDC; this one is a world-space
     * primitive, so it follows the unit-cube convention.
     */
    public static Mesh triangle() {
        float[] positions = {
                -0.5f, -0.5f, 0,
                +0.5f, -0.5f, 0,
                0, +0.5f, 0
        };
        float[] normals = {0, 0, 1, 0, 0, 1, 0, 0, 1};
        float[] uvs = {0, 0, 1, 0, 0.5f, 1};
        return new Mesh(positions, normals, uvs, new int[]{0, 1, 2});
    }

    /** A quad in the XY plane, facing +Z, 1 metre on a side, centred on the origin. */
    public static Mesh quad() {
        float[] positions = {
                -0.5f, -0.5f, 0,
                +0.5f, -0.5f, 0,
                +0.5f, +0.5f, 0,
                -0.5f, +0.5f, 0
        };
        float[] normals = {0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1};
        float[] uvs = {0, 0, 1, 0, 1, 1, 0, 1};
        return new Mesh(positions, normals, uvs, new int[]{0, 1, 2, 0, 2, 3});
    }

    /** A cube, 1 metre on a side, centred on the origin. 24 vertices: 4 per face, so each face has its own normals and UVs. */
    public static Mesh cube() {
        Builder b = new Builder();
        // Each face: 4 corners, counter-clockwise seen from outside.
        b.face(new float[]{0, 0, 1},
                new float[][]{{-0.5f, -0.5f, 0.5f}, {0.5f, -0.5f, 0.5f}, {0.5f, 0.5f, 0.5f}, {-0.5f, 0.5f, 0.5f}});
        b.face(new float[]{0, 0, -1},
                new float[][]{{0.5f, -0.5f, -0.5f}, {-0.5f, -0.5f, -0.5f}, {-0.5f, 0.5f, -0.5f}, {0.5f, 0.5f, -0.5f}});
        b.face(new float[]{1, 0, 0},
                new float[][]{{0.5f, -0.5f, 0.5f}, {0.5f, -0.5f, -0.5f}, {0.5f, 0.5f, -0.5f}, {0.5f, 0.5f, 0.5f}});
        b.face(new float[]{-1, 0, 0},
                new float[][]{{-0.5f, -0.5f, -0.5f}, {-0.5f, -0.5f, 0.5f}, {-0.5f, 0.5f, 0.5f}, {-0.5f, 0.5f, -0.5f}});
        b.face(new float[]{0, 1, 0},
                new float[][]{{-0.5f, 0.5f, 0.5f}, {0.5f, 0.5f, 0.5f}, {0.5f, 0.5f, -0.5f}, {-0.5f, 0.5f, -0.5f}});
        b.face(new float[]{0, -1, 0},
                new float[][]{{-0.5f, -0.5f, -0.5f}, {0.5f, -0.5f, -0.5f}, {0.5f, -0.5f, 0.5f}, {-0.5f, -0.5f, 0.5f}});
        return b.build();
    }

    /**
     * A plane in the XZ plane (y = 0), facing +Y, 1 metre on a
     * side, centred on the origin, divided into
     * {@code segments} x {@code segments} quads. A 1-segment
     * plane is a single quad; more segments give the terrain
     * displacement of later phases something to move.
     */
    public static Mesh plane(int segments) {
        if (segments < 1) {
            throw new IllegalArgumentException("Plane segments must be >= 1, got " + segments);
        }
        Builder b = new Builder();
        // One shared grid of (segments + 1)^2 vertices: neighbouring
        // quads share their edge vertices, so a 4-segment plane is
        // 25 vertices, not 64. Every vertex has the same normal (+Y)
        // and its own UV, so sharing is exact.
        for (int z = 0; z <= segments; z++) {
            for (int x = 0; x <= segments; x++) {
                float px = -0.5f + (float) x / segments;
                float pz = -0.5f + (float) z / segments;
                b.addVertex(px, 0, pz, 0, 1, 0, (float) x / segments, (float) z / segments);
            }
        }
        int row = segments + 1;
        for (int z = 0; z < segments; z++) {
            for (int x = 0; x < segments; x++) {
                int base = z * row + x;
                // Winding for +Y: seen from above, counter-clockwise.
                b.addTriangle(base, base + row + 1, base + 1);
                b.addTriangle(base, base + row, base + row + 1);
            }
        }
        return b.build();
    }

    /** A plane with a single quad — the usual ground plane. */
    public static Mesh plane() {
        return plane(1);
    }

    /**
     * A sphere of radius 0.5 (1 metre across), centred on the
     * origin. {@code segments} is the number of slices around the
     * equator, {@code rings} the number of bands from pole to
     * pole; both must be at least 3. Normals point outwards from
     * the centre, UVs wrap the sphere once.
     */
    public static Mesh sphere(int segments, int rings) {
        if (segments < 3) {
            throw new IllegalArgumentException("Sphere segments must be >= 3, got " + segments);
        }
        if (rings < 3) {
            throw new IllegalArgumentException("Sphere rings must be >= 3, got " + rings);
        }
        Builder b = new Builder();
        // One vertex per pole: a full ring at a pole would be
        // (segments + 1) copies of the same point, and the
        // triangles between them would be degenerate (zero area).
        int topPole = b.addVertex(0, 0.5f, 0, 0, 1, 0, 0.5f, 0);
        int firstRing = b.vertexCount();
        for (int ring = 1; ring < rings; ring++) {
            float v = (float) ring / rings;
            float phi = (float) (Math.PI * ring / rings);
            float sinPhi = (float) Math.sin(phi);
            float cosPhi = (float) Math.cos(phi);
            for (int segment = 0; segment <= segments; segment++) {
                float u = (float) segment / segments;
                float theta = (float) (2 * Math.PI * segment / segments);
                float sinTheta = (float) Math.sin(theta);
                float cosTheta = (float) Math.cos(theta);
                float x = 0.5f * sinPhi * cosTheta;
                float y = 0.5f * cosPhi;
                float z = 0.5f * sinPhi * sinTheta;
                // The normal of a sphere is the position direction.
                b.addVertex(x, y, z, x * 2, y * 2, z * 2, u, v);
            }
        }
        int bottomPole = b.addVertex(0, -0.5f, 0, 0, -1, 0, 0.5f, 1);
        int row = segments + 1;
        int lastRing = firstRing + (rings - 2) * row;
        // Top fan: pole, then the first ring.
        for (int segment = 0; segment < segments; segment++) {
            b.addTriangle(topPole, firstRing + segment + 1, firstRing + segment);
        }
        // Middle bands: quads between consecutive rings.
        for (int ring = 0; ring < rings - 2; ring++) {
            for (int segment = 0; segment < segments; segment++) {
                int a = firstRing + ring * row + segment;
                int c = a + row;
                b.addTriangle(a, a + 1, c);
                b.addTriangle(a + 1, c + 1, c);
            }
        }
        // Bottom fan: the last ring, then the pole.
        for (int segment = 0; segment < segments; segment++) {
            b.addTriangle(bottomPole, lastRing + segment, lastRing + segment + 1);
        }
        return b.build();
    }

    /** A sphere with 32 segments and 16 rings — smooth at any reasonable distance. */
    public static Mesh sphere() {
        return sphere(32, 16);
    }

    /**
     * A cylinder of radius 0.5 and height 1, centred on the
     * origin, axis along Y, with flat caps. {@code segments} is
     * the number of slices around the axis and must be at least 3.
     */
    public static Mesh cylinder(int segments) {
        if (segments < 3) {
            throw new IllegalArgumentException("Cylinder segments must be >= 3, got " + segments);
        }
        Builder b = new Builder();
        // Side wall.
        for (int i = 0; i <= segments; i++) {
            float u = (float) i / segments;
            float theta = (float) (2 * Math.PI * i / segments);
            float cos = (float) Math.cos(theta);
            float sin = (float) Math.sin(theta);
            b.addVertex(0.5f * cos, -0.5f, 0.5f * sin, cos, 0, sin, u, 0);
            b.addVertex(0.5f * cos, +0.5f, 0.5f * sin, cos, 0, sin, u, 1);
        }
        for (int i = 0; i < segments; i++) {
            int a = i * 2;
            b.addTriangle(a, a + 1, a + 2);
            b.addTriangle(a + 1, a + 3, a + 2);
        }
        // Top cap (+Y): a fan around the centre vertex.
        int topCentre = b.addVertex(0, 0.5f, 0, 0, 1, 0, 0.5f, 0.5f);
        int topStart = b.vertexCount();
        for (int i = 0; i <= segments; i++) {
            float theta = (float) (2 * Math.PI * i / segments);
            float cos = (float) Math.cos(theta);
            float sin = (float) Math.sin(theta);
            b.addVertex(0.5f * cos, 0.5f, 0.5f * sin, 0, 1, 0, 0.5f + 0.5f * cos, 0.5f + 0.5f * sin);
        }
        for (int i = 0; i < segments; i++) {
            b.addTriangle(topCentre, topStart + i + 1, topStart + i);
        }
        // Bottom cap (−Y): the fan winds the other way.
        int bottomCentre = b.addVertex(0, -0.5f, 0, 0, -1, 0, 0.5f, 0.5f);
        int bottomStart = b.vertexCount();
        for (int i = 0; i <= segments; i++) {
            float theta = (float) (2 * Math.PI * i / segments);
            float cos = (float) Math.cos(theta);
            float sin = (float) Math.sin(theta);
            b.addVertex(0.5f * cos, -0.5f, 0.5f * sin, 0, -1, 0, 0.5f + 0.5f * cos, 0.5f + 0.5f * sin);
        }
        for (int i = 0; i < segments; i++) {
            b.addTriangle(bottomCentre, bottomStart + i, bottomStart + i + 1);
        }
        return b.build();
    }

    /** A cylinder with 32 segments — smooth at any reasonable distance. */
    public static Mesh cylinder() {
        return cylinder(32);
    }

    /** A small builder for the factory methods: appends vertices and triangles, then builds a Mesh. */
    private static final class Builder {
        private final List<Float> positions = new ArrayList<>();
        private final List<Float> normals = new ArrayList<>();
        private final List<Float> uvs = new ArrayList<>();
        private final List<Integer> indices = new ArrayList<>();

        int vertexCount() {
            return positions.size() / 3;
        }

        int addVertex(float x, float y, float z, float nx, float ny, float nz, float u, float v) {
            positions.add(x);
            positions.add(y);
            positions.add(z);
            normals.add(nx);
            normals.add(ny);
            normals.add(nz);
            uvs.add(u);
            uvs.add(v);
            return vertexCount() - 1;
        }

        /** Adds one quad as two triangles, with the given face normal and full 0..1 UVs. */
        void face(float[] normal, float[][] corners) {
            int base = vertexCount();
            float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
            for (int i = 0; i < 4; i++) {
                addVertex(corners[i][0], corners[i][1], corners[i][2],
                        normal[0], normal[1], normal[2], uv[i][0], uv[i][1]);
            }
            addTriangle(base, base + 1, base + 2);
            addTriangle(base, base + 2, base + 3);
        }

        void addTriangle(int a, int b, int c) {
            indices.add(a);
            indices.add(b);
            indices.add(c);
        }

        Mesh build() {
            return new Mesh(toFloatArray(positions), toFloatArray(normals), toFloatArray(uvs),
                    indices.stream().mapToInt(Integer::intValue).toArray());
        }

        private static float[] toFloatArray(List<Float> values) {
            float[] out = new float[values.size()];
            for (int i = 0; i < values.size(); i++) {
                out[i] = values.get(i);
            }
            return out;
        }
    }
}

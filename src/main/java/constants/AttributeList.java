package constants;

/**
 * Vertex attribute locations, shared by every shader in the
 * engine. The locations are fixed (Chapter 03 §3.1a): a mesh's
 * attributes always arrive at the same locations, whichever shader
 * draws it, so a mesh never has to be re-bound per material.
 *
 * <p>Created by tynut on 12/09/2016; locations 1 and 2 were
 * restored for Issue 08, when meshes gained normals and UVs.
 * The old {@code COLOURS} slot (2) is now {@code UVS} — colour
 * comes from the material and its texture, not the vertex.</p>
 */
public final class AttributeList {

    private AttributeList() {
    }

    /** Vertex positions. */
    public static final int POSITIONS = 0;
    /** Vertex normals. */
    public static final int NORMALS = 1;
    /** Texture coordinates (UVs). */
    public static final int UVS = 2;
}

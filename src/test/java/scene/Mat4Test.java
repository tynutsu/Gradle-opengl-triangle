package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class Mat4Test {

    @Test
    void billboardFacesTheCameraAndKeepsItsWorldPosition() {
        Mat4 view = Mat4.lookAt(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(0, 1, 0));
        Mat4 billboard = Mat4.billboard(new Vec3(2, 3, 4), view, Vec3.ONE);

        assertEquals(new Vec3(2, 3, 4), billboard.transformPoint(Vec3.ZERO));
        assertEquals(new Vec3(-1, 0, 0), billboard.transformDirection(new Vec3(0, 0, 1)));
    }
}

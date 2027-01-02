package titd.look;

import viewpoint.api.render.DrawCallback;
import viewpoint.api.render.DrawContext;
import viewpoint.api.render.FrameView;
import viewpoint.api.render.GpuMesh;
import viewpoint.api.render.GpuProgram;
import viewpoint.api.render.Primitive;

/** Once a picture, when everything solid is drawn: takes note of Viewpoint's camera, and draws the fire where only sky is behind it. */
final class Fire implements DrawCallback {
    private static final double FAR = 120;          // tiles: the fire against the sky stands behind everything nearer
    private GpuProgram sky;
    private GpuMesh sheet;

    @Override
    public void draw(DrawContext c) {
        FrameView f = c.view();
        Look.view = f;
        if (System.nanoTime() - Look.told > 500_000_000L) return;          // the Lua side is silent: no game, or the game's own view
        for (int i = 0; i < 3; i++) {
            double[] b = Look.stands.get(i);
            if (b != null && b[3] < 1.5 && b[7] > 0.01) sky(c, f, scene(f, b[0], b[1], b[2], 1 + b[3]), scene(f, b[4], b[5], b[6], b[7]), (float) Look.clock, (float) b[7]);
        }
    }

    /** From the world (tiles, height in floors) to Viewpoint's lengths: tiles, y up, from a point near the player, and both ways across the map counted backwards. */
    static float[] scene(FrameView f, double x, double y, double z, double w) {
        return new float[] { (float) (f.sceneOrigin().x() - x), (float) ((z - f.sceneOrigin().z()) * Look.UP), (float) (f.sceneOrigin().y() - y), (float) w };
    }

    private void sky(DrawContext c, FrameView f, float[] foot, float[] head, float clock, float seen) {
        if (sky == null) {
            sky = c.gpu().program(Glsl.SKY_VERT, Glsl.SKY_FRAG);
            sheet = c.gpu().mesh(c.gpu().buffer(32).upload(new float[] { -1, -1, 1, -1, -1, 1, 1, 1 }), 2);
        }
        float[] turn = f.view().clone(), lens = f.projection();
        turn[12] = turn[13] = turn[14] = 0;          // everything is told from the camera already
        float x = (foot[0] + head[0]) / 2 - (float) f.eye().x(), y = Math.max(head[1] - 0.42f, foot[1] + 0.3f) - (float) f.eye().y(), z = (foot[2] + head[2]) / 2 - (float) f.eye().z();
        float flat = Math.max(0.001f, (float) Math.hypot(x, z));
        sky.setMatrix("fView", turn).setMatrix("fProjection", lens).set("fMiddle", x, y, z).set("fAcross", -z / flat, 0, x / flat)
            .set("fClock", clock).set("fSeen", seen).set("fDepth", (float) ((lens[14] / FAR - lens[10]) * 0.5 + 0.5));
        c.gpu().draw(sky, sheet, Primitive.TRIANGLE_STRIP, 0, 4);
    }
}

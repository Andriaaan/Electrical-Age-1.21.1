package mods.eln.client.render;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;

import java.util.ArrayList;
import java.util.List;

/**
 * Round things as quads: tubes, cones and rings about any axis, with normals smoothed round the circumference (the
 * light pipeline shades by vertex normal), and boxes. Coordinates in blocks; texture coordinates 0..1 within a sprite.
 * Quads are wound to face their normals whatever order the corners come in.
 */
final class StoreMesh {
    record Vtx(double x, double y, double z, double u, double v, double nx, double ny, double nz) {
    }

    record Quad(TextureAtlasSprite sprite, Vtx[] v) {
    }

    /** An axis frame: origin, axis a, and e1, e2 across it (dir(phi) = e1 cos phi + e2 sin phi). */
    record Frame(double[] o, double[] a, double[] e1, double[] e2) {
        double[] at(double t, double r, double phi) {
            double c = Math.cos(phi), s = Math.sin(phi);
            return new double[]{o[0] + a[0] * t + (e1[0] * c + e2[0] * s) * r, o[1] + a[1] * t + (e1[1] * c + e2[1] * s) * r,
                o[2] + a[2] * t + (e1[2] * c + e2[2] * s) * r};
        }

        /** A direction from radial and axial parts at phi. */
        double[] dir(double radial, double axial, double phi) {
            double c = Math.cos(phi), s = Math.sin(phi);
            double[] d = {(e1[0] * c + e2[0] * s) * radial + a[0] * axial, (e1[1] * c + e2[1] * s) * radial + a[1] * axial,
                (e1[2] * c + e2[2] * s) * radial + a[2] * axial};
            double l = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            return l == 0 ? d : new double[]{d[0] / l, d[1] / l, d[2] / l};
        }
    }

    static double[] v(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    final List<Quad> quads = new ArrayList<>();
    /** Segments round, and the angle of the first corner (facets centred on multiples of 2 pi / n need pi / n). */
    final int n;
    final double phase;

    StoreMesh(int n) {
        this.n = n;
        this.phase = Math.PI / n;
    }

    static Vtx vtx(double[] p, double u, double v, double[] nn) {
        return new Vtx(p[0], p[1], p[2], u, v, nn[0], nn[1], nn[2]);
    }

    /** A quad, turned to face the way its corners' normals point. */
    void quad(TextureAtlasSprite s, Vtx a, Vtx b, Vtx c, Vtx d) {
        double[] p = {c.x - a.x, c.y - a.y, c.z - a.z}, q = {d.x - b.x, d.y - b.y, d.z - b.z};
        double cx = p[1] * q[2] - p[2] * q[1], cy = p[2] * q[0] - p[0] * q[2], cz = p[0] * q[1] - p[1] * q[0];
        double nx = a.nx + b.nx + c.nx + d.nx, ny = a.ny + b.ny + c.ny + d.ny, nz = a.nz + b.nz + c.nz + d.nz;
        quads.add(cx * nx + cy * ny + cz * nz >= 0 ? new Quad(s, new Vtx[]{a, b, c, d}) : new Quad(s, new Vtx[]{a, d, c, b}));
    }

    /**
     * The side of a cone from radius r0 at t0 to r1 at t1 (a tube if equal): normals from (radial, axial) parts n0 at the
     * first end, n1 at the second (null: square to the side, outward; inward flips them). Texture: u round, repeated
     * uRep times; v from t0 (v0) to t1 (v1).
     */
    void tube(TextureAtlasSprite s, Frame f, double t0, double r0, double t1, double r1, double[] n0, double[] n1, boolean inward,
              int uRep, double v0, double v1) {
        if (n0 == null) {
            double dr = r1 - r0, dt = t1 - t0;
            n0 = n1 = new double[]{dt, -dr};
            if (dt < 0) n0 = n1 = new double[]{-dt, dr};
        }
        double sign = inward ? -1 : 1;
        int per = Math.max(1, n / uRep);
        for (int k = 0; k < n; k++) {
            double a = phase + 2 * Math.PI * k / n, b = phase + 2 * Math.PI * (k + 1) / n;
            double ua = (double) (k % per) / per, ub = (double) (k % per + 1) / per;
            double[] na = f.dir(sign * n0[0], sign * n0[1], a), nb = f.dir(sign * n0[0], sign * n0[1], b);
            double[] ma = f.dir(sign * n1[0], sign * n1[1], a), mb = f.dir(sign * n1[0], sign * n1[1], b);
            quad(s, vtx(f.at(t0, r0, a), ua, v0, na), vtx(f.at(t0, r0, b), ub, v0, nb),
                vtx(f.at(t1, r1, b), ub, v1, mb), vtx(f.at(t1, r1, a), ua, v1, ma));
        }
    }

    /** A flat ring (rIn 0: a disc) at t facing +axis (up) or -axis; the texture laid flat, its square spanning rTex. */
    void ring(TextureAtlasSprite s, Frame f, double t, double rIn, double rOut, boolean up, double rTex) {
        double[] nn = up ? f.a : new double[]{-f.a[0], -f.a[1], -f.a[2]};
        for (int k = 0; k < n; k++) {
            double a = phase + 2 * Math.PI * k / n, b = phase + 2 * Math.PI * (k + 1) / n;
            quad(s, flat(f, t, rIn, a, rTex, nn), flat(f, t, rIn, b, rTex, nn), flat(f, t, rOut, b, rTex, nn), flat(f, t, rOut, a, rTex, nn));
        }
    }

    private static Vtx flat(Frame f, double t, double r, double phi, double rTex, double[] nn) {
        double c = Math.cos(phi) * r, sn = Math.sin(phi) * r;
        return vtx(f.at(t, r, phi), 0.5 + sn / (2 * rTex), 0.5 - c / (2 * rTex), nn);
    }

    /** A box; each face's texture stretched over it. */
    void box(TextureAtlasSprite s, double x0, double y0, double z0, double x1, double y1, double z1) {
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] faces = {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {3, 2, 6, 7}, {4, 5, 1, 0}};
        double[][] norms = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        double[][] uv = {{1, 1}, {0, 1}, {0, 0}, {1, 0}};
        for (int i = 0; i < 6; i++) {
            Vtx[] q = new Vtx[4];
            for (int j = 0; j < 4; j++) q[j] = vtx(c[faces[i][j]], uv[j][0], uv[j][1], norms[i]);
            quad(s, q[0], q[1], q[2], q[3]);
        }
    }

    /**
     * Baked: turned about the block's centre by quarter turns (0..3, clockwise from above), then, for an item, moved
     * so (cx, cy, cz) is the block's centre and scaled by scale.
     */
    List<BakedQuad> bake(int quarterTurns, double[] centre, double scale) {
        List<BakedQuad> out = new ArrayList<>();
        for (Quad q : quads) {
            Vtx[] t = new Vtx[4];
            for (int i = 0; i < 4; i++) {
                Vtx v = q.v[i];
                double x = v.x, z = v.z, nx = v.nx, nz = v.nz;
                for (int r = 0; r < quarterTurns; r++) {   // (dx, dz) -> (-dz, dx) about 0.5: north to east
                    double x2 = 1 - z, z2 = x, nx2 = -nz, nz2 = nx;
                    x = x2;
                    z = z2;
                    nx = nx2;
                    nz = nz2;
                }
                double y = v.y;
                if (centre != null) {
                    x = (x - centre[0]) * scale + 0.5;
                    y = (y - centre[1]) * scale + 0.5;
                    z = (z - centre[2]) * scale + 0.5;
                }
                t[i] = new Vtx(x, y, z, v.u, v.v, nx, v.ny, nz);
            }
            double ax = 0, ay = 0, az = 0;
            for (Vtx v : t) {
                ax += v.nx;
                ay += v.ny;
                az += v.nz;
            }
            QuadBakingVertexConsumer b = new QuadBakingVertexConsumer();
            b.setSprite(q.sprite);
            b.setDirection(Direction.getNearest(ax, ay, az));
            b.setShade(true);
            b.setHasAmbientOcclusion(false);
            b.setTintIndex(-1);
            for (Vtx v : t)
                b.addVertex((float) v.x, (float) v.y, (float) v.z).setColor(255, 255, 255, 255)
                    .setUv(q.sprite.getU((float) v.u), q.sprite.getV((float) v.v)).setNormal((float) v.nx, (float) v.ny, (float) v.nz);
            out.add(b.bakeQuad());
        }
        return out;
    }
}

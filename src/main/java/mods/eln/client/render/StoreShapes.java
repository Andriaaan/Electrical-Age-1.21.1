package mods.eln.client.render;

import mods.eln.oil.logistics.StorageTankBlock;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import java.util.function.Function;

import static mods.eln.client.render.StoreMesh.v;

/**
 * The fuel barrel and the storage tank, as meshes facing north (their fronts, where the sight gauge is, to -z). The
 * gauges' glass is where FluidStoreRender draws the liquid: GAUGE_* below.
 */
final class StoreShapes {
    private StoreShapes() {
    }

    /** Barrel: radius, and its sight gauge (a strip on the front): glass x, y range, front face z. */
    static final double B_R = 0.44, B_HOOP = 0.022, B_CHIME = 0.016;
    static final double B_GX0 = 0.465, B_GX1 = 0.535, B_GY0 = 0.12, B_GY1 = 0.88, B_GZ = 0.028;
    /** Tank: gauge on the front head (controller-local, north frame). */
    static final double T_GX0 = 0.93, T_GX1 = 1.07, T_GY0 = 0.42, T_GY1 = 1.78, T_GZ = -0.995;
    /** Tank: shell from z = T_Z0 (front) to T_Z1, heads DISH deep beyond. */
    static final double T_Z0 = -0.82, T_Z1 = 1.82, T_DISH = 0.16;

    /** The glass inside a gauge's frame (the gauge texture: frame 8 px of 32 each side, 2 px top and bottom). */
    static double[] glass(double x0, double y0, double x1, double y1) {
        double w = (x1 - x0) * 8 / 32, h = (y1 - y0) * 2 / 32;
        return new double[]{x0 + w, y0 + h, x1 - w, y1 - h};
    }

    static StoreMesh barrel(Function<String, TextureAtlasSprite> tex) {
        StoreMesh m = new StoreMesh(24);
        var shell = tex.apply("shell");
        var lid = tex.apply("lid");
        var bottom = tex.apply("bottom");
        var hoop = tex.apply("hoop");
        var bung = tex.apply("bung");
        var gauge = tex.apply("gauge");
        // up the barrel's axis; phi 0 is north (the front), 90 degrees east
        var f = new StoreMesh.Frame(v(0.5, 0, 0.5), v(0, 1, 0), v(0, 0, -1), v(1, 0, 0));
        double r = B_R, rc = r + B_CHIME;
        m.tube(shell, f, 0.04, r, 0.96, r, null, null, false, 3, 1, 0);
        // the chimes (rolled rims), the bottom
        m.tube(hoop, f, 0, rc, 0.05, rc, null, null, false, 6, 1, 0);
        m.ring(hoop, f, 0.05, r, rc, true, rc);
        m.ring(bottom, f, 0, 0, rc, false, rc);
        m.tube(hoop, f, 0.95, rc, 1, rc, null, null, false, 6, 1, 0);
        m.ring(hoop, f, 0.95, r, rc, false, rc);
        m.ring(hoop, f, 1, r - 0.02, rc, true, rc);
        m.tube(hoop, f, 0.955, r - 0.02, 1, r - 0.02, null, null, true, 6, 1, 0);
        m.ring(lid, f, 0.955, 0, r - 0.02, true, r - 0.02);
        // the rolling hoops
        for (double y : new double[]{0.32, 0.65}) {
            double h = 0.045, rh = r + B_HOOP;
            m.tube(hoop, f, y, rh, y + h, rh, null, null, false, 6, 1, 0);
            m.ring(hoop, f, y + h, r, rh, true, rh);
            m.ring(hoop, f, y, r, rh, false, rh);
        }
        // the bungs: a big one and a vent
        double[][] bungs = {{0.5 + 0.24, 0.5 + 0.06, 0.058}, {0.5 - 0.25, 0.5 - 0.04, 0.036}};
        for (double[] b : bungs) {
            var bf = new StoreMesh.Frame(v(b[0], 0, b[1]), v(0, 1, 0), v(0, 0, -1), v(1, 0, 0));
            m.tube(bung, bf, 0.955, b[2], 0.985, b[2], null, null, false, 1, 1, 0.8);
            m.ring(bung, bf, 0.985, 0, b[2], true, b[2]);
        }
        // the sight gauge on the front, standing proud of the hoops
        m.box(gauge, B_GX0, B_GY0, B_GZ, B_GX1, B_GY1, 0.5 - r + 0.01);
        return m;
    }

    static StoreMesh tank(Function<String, TextureAtlasSprite> tex) {
        StoreMesh m = new StoreMesh(32);
        var shell = tex.apply("shell");
        var head = tex.apply("head");
        var band = tex.apply("band");
        var saddle = tex.apply("saddle");
        var hatch = tex.apply("hatch");
        var gauge = tex.apply("gauge");
        double r = StorageTankBlock.R, ay = StorageTankBlock.AXIS_Y;
        // along the tank towards its front (-z), t = -z; phi 0 is up, 90 degrees east
        var f = new StoreMesh.Frame(v(1, ay, 0), v(0, 0, -1), v(0, 1, 0), v(1, 0, 0));
        double front = -T_Z0, back = -T_Z1;
        double[] cuts = {back, back + (front - back) / 3, back + 2 * (front - back) / 3, front};
        for (int i = 0; i < 3; i++) m.tube(shell, f, cuts[i], r, cuts[i + 1], r, null, null, false, 4, 1, 0);
        // dished heads: rings of an ellipsoid, normals from its gradient
        double[] alpha = {0, 20, 40, 58, 74, 90};
        for (int end = 0; end < 2; end++) {
            double t0 = end == 0 ? front : back, sgn = end == 0 ? 1 : -1;
            for (int i = 0; i + 1 < alpha.length; i++) {
                double a = Math.toRadians(alpha[i]), b = Math.toRadians(alpha[i + 1]);
                double[] na = {Math.cos(a) / r, sgn * Math.sin(a) / T_DISH}, nb = {Math.cos(b) / r, sgn * Math.sin(b) / T_DISH};
                double ta = t0 + sgn * T_DISH * Math.sin(a), tb = t0 + sgn * T_DISH * Math.sin(b);
                double ra = r * Math.cos(a), rb = r * Math.cos(b);
                headRing(m, head, f, ta, ra, tb, rb, na, nb, r);
            }
        }
        // the straps over the saddles, and the saddles on their base plates
        for (double zc : new double[]{-0.15, 1.15}) {
            double rb = r + 0.018, t0 = -zc - 0.05, t1 = -zc + 0.05;
            m.tube(band, f, t0, rb, t1, rb, null, null, false, 8, 1, 0);
            m.ring(band, f, t1, r, rb, true, rb);
            m.ring(band, f, t0, r, rb, false, rb);
            m.box(saddle, 0.24, 0.05, zc - 0.1, 1.76, 0.56, zc + 0.1);
            m.box(saddle, 0.14, 0, zc - 0.16, 1.86, 0.05, zc + 0.16);
        }
        // the manhole on top, mid-length, and a filler nozzle at the back
        var mf = new StoreMesh.Frame(v(1, 0, 0.5), v(0, 1, 0), v(0, 0, -1), v(1, 0, 0));
        m.tube(hatch, mf, ay + r - 0.08, 0.22, 1.93, 0.22, null, null, false, 4, 1, 0.5);
        m.tube(hatch, mf, 1.93, 0.27, 1.99, 0.27, null, null, false, 4, 1, 0.8);
        m.ring(hatch, mf, 1.93, 0.22, 0.27, false, 0.27);
        m.ring(hatch, mf, 1.99, 0, 0.27, true, 0.27);
        var nf = new StoreMesh.Frame(v(1, 0, 1.45), v(0, 1, 0), v(0, 0, -1), v(1, 0, 0));
        m.tube(saddle, nf, ay + r - 0.06, 0.07, 1.95, 0.07, null, null, false, 2, 1, 0.5);
        m.tube(saddle, nf, 1.95, 0.1, 1.99, 0.1, null, null, false, 2, 1, 0.8);
        m.ring(saddle, nf, 1.95, 0.07, 0.1, false, 0.1);
        m.ring(hatch, nf, 1.99, 0, 0.1, true, 0.1);
        // the sight gauge on the front head
        m.box(gauge, T_GX0, T_GY0, T_GZ, T_GX1, T_GY1, -0.8);
        return m;
    }

    /** A head's ring: the head texture laid flat across it (as a disc of radius rTex). */
    private static void headRing(StoreMesh m, TextureAtlasSprite s, StoreMesh.Frame f, double ta, double ra, double tb, double rb,
                                 double[] na, double[] nb, double rTex) {
        for (int k = 0; k < m.n; k++) {
            double a = m.phase + 2 * Math.PI * k / m.n, b = m.phase + 2 * Math.PI * (k + 1) / m.n;
            m.quad(s, flatVtx(f, ta, ra, a, rTex, f.dir(na[0], na[1], a)), flatVtx(f, ta, ra, b, rTex, f.dir(na[0], na[1], b)),
                flatVtx(f, tb, rb, b, rTex, f.dir(nb[0], nb[1], b)), flatVtx(f, tb, rb, a, rTex, f.dir(nb[0], nb[1], a)));
        }
    }

    private static StoreMesh.Vtx flatVtx(StoreMesh.Frame f, double t, double r, double phi, double rTex, double[] nn) {
        return StoreMesh.vtx(f.at(t, r, phi), 0.5 + Math.sin(phi) * r / (2 * rTex), 0.5 - Math.cos(phi) * r / (2 * rTex), nn);
    }
}

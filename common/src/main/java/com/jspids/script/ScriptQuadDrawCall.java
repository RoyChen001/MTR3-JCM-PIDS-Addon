package com.jspids.script;

import mtr.data.IGui;
import net.minecraft.resources.ResourceLocation;

/**
 * {@code QuadDrawCall.create()...} drawn through {@code ctx.renderManager()}.
 *
 * <p>Defaults to {@code mtr:textures/block/white.png} so packs that omit {@code .texture()}
 * (such as {@code JREAST_zairai_lcd_pids_v1.4}'s {@code housing.js}) draw cleanly instead of
 * throwing during {@link #validate()}.</p>
 */
public class ScriptQuadDrawCall extends ScriptDrawCall<ScriptQuadDrawCall> {

    public static final ResourceLocation DEFAULT_WHITE_TEXTURE = new ResourceLocation("mtr", "textures/block/white.png");

    private String renderType = "EXTERIOR";
    private ResourceLocation textureId = DEFAULT_WHITE_TEXTURE;
    private int color = IGui.ARGB_WHITE;
    private float alpha = 1.0F;
    private int light = IGui.MAX_LIGHT_GLOWING;
    private boolean hasCustomLight = false;
    private float u1 = 0F;
    private float v1 = 0F;
    private float u2 = 1F;
    private float v2 = 1F;
    private ScriptMath.Matrices customMatrices = null;
    private ScriptMath.Vector3f normal = new ScriptMath.Vector3f(0, 0, 1);
    private final ScriptMath.Vector3f[] vertices = new ScriptMath.Vector3f[4];

    private ScriptQuadDrawCall() {
        super(0, 0);
    }

    /** {@code QuadDrawCall.create()} */
    public static ScriptQuadDrawCall create() {
        return new ScriptQuadDrawCall();
    }

    /** {@code QuadDrawCall.create(name)} — JCM 2.3 overload accepting an optional debug name. */
    public static ScriptQuadDrawCall create(String ignoredName) {
        return new ScriptQuadDrawCall();
    }

    public ScriptQuadDrawCall renderType(String renderType) {
        this.renderType = renderType == null ? "" : renderType;
        return this;
    }

    public ScriptQuadDrawCall texture(Object id) {
        if (id == null) {
            this.textureId = DEFAULT_WHITE_TEXTURE;
        } else if (id instanceof ResourceLocation rl) {
            this.textureId = rl;
        } else {
            this.textureId = ScriptPaths.resource(String.valueOf(id));
        }
        return this;
    }

    public ScriptQuadDrawCall color(int color) {
        this.color = color;
        return this;
    }

    public ScriptQuadDrawCall alpha(float alpha) {
        this.alpha = Math.max(0F, Math.min(1F, alpha));
        return this;
    }

    public ScriptQuadDrawCall light(int light) {
        this.light = light;
        this.hasCustomLight = true;
        return this;
    }

    public ScriptQuadDrawCall uv(float u, float v) {
        this.u1 = 0F;
        this.v1 = 0F;
        this.u2 = u;
        this.v2 = v;
        return this;
    }

    public ScriptQuadDrawCall uv(float u1, float v1, float u2, float v2) {
        this.u1 = u1;
        this.v1 = v1;
        this.u2 = u2;
        this.v2 = v2;
        return this;
    }

    public ScriptQuadDrawCall matrices(Object matrices) {
        if (matrices instanceof ScriptMath.Matrices m) {
            this.customMatrices = m;
        }
        return this;
    }

    public ScriptQuadDrawCall normal(double x, double y, double z) {
        this.normal = new ScriptMath.Vector3f(x, y, z);
        return this;
    }

    public ScriptQuadDrawCall quad(Object a, Object b, Object c, Object d) {
        this.vertices[0] = asVector(a);
        this.vertices[1] = asVector(b);
        this.vertices[2] = asVector(c);
        this.vertices[3] = asVector(d);
        return this;
    }

    private static ScriptMath.Vector3f asVector(Object value) {
        if (!(value instanceof ScriptMath.Vector3f vec)) {
            throw new IllegalArgumentException("quad() expects four Vector3f corners, got "
                    + (value == null ? "null" : value.getClass().getName()));
        }
        return vec;
    }

    @Override
    public void validate() {
        if (textureId == null) {
            textureId = DEFAULT_WHITE_TEXTURE;
        }
        for (ScriptMath.Vector3f vertex : vertices) {
            if (vertex == null) {
                throw new IllegalStateException("QuadDrawCall needs four corners via quad(...)");
            }
        }
    }

    @Override
    void draw(ScriptRenderContext ctx, float z) {
        ctx.drawQuad(this, z);
    }

    String renderType() {
        return renderType;
    }

    ResourceLocation textureId() {
        return textureId == null ? DEFAULT_WHITE_TEXTURE : textureId;
    }

    int color() {
        return color;
    }

    float alpha() {
        return alpha;
    }

    int light() {
        return hasCustomLight ? light : IGui.MAX_LIGHT_GLOWING;
    }

    float u1() { return u1; }
    float v1() { return v1; }
    float u2() { return u2; }
    float v2() { return v2; }

    ScriptMath.Matrices customMatrices() {
        return customMatrices;
    }

    ScriptMath.Vector3f normal() {
        return normal;
    }

    ScriptMath.Vector3f vertex(int index) {
        return vertices[index];
    }

    @Override
    public String toString() {
        return "QuadDrawCall(texture=" + textureId() + " color=" + String.format("%08X", color)
                + " alpha=" + alpha
                + " normal=" + normal.x() + "," + normal.y() + "," + normal.z() + ")";
    }
}

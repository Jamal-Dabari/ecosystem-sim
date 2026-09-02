package dev.jamal.ecosystem.ecosystemsimulation.game.demo;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Sphere;

/**
 * Isolated test: a procedurally-shaded moon lit by a directional "sun".
 *
 * Drop-in:  stateManager.attach(new MoonDemo());
 * Rip-out:  delete that line and this file. Touches nothing else.
 *
 * Assets expected: MatDefs/Moon/Moon.j3md, Shaders/Moon/Moon.{vert,frag}
 */
public class MoonDemo extends BaseAppState {

    // Earth sits at the origin with radius 6371, so place the moon beside it, scaled up to be visible.
    private static final float MOON_RADIUS = 1737f;
    private static final Vector3f MOON_POSITION = new Vector3f(14000f, 0f, 0f);
    private static final Vector3f SUN_DIRECTION = new Vector3f(-0.5f, -0.4f, -0.6f);

    private AssetManager assetManager;
    private Node rootNode;
    private Node moonNode;      // single wrapper -> one attach/detach
    private Material moonMat;
    private DirectionalLight sun;

    @Override
    protected void initialize(Application app) {
        this.assetManager = app.getAssetManager();
        this.rootNode = ((SimpleApplication) app).getRootNode();

        moonNode = new Node("MoonDemoNode");

        Sphere sphereMesh = new Sphere(64, 64, MOON_RADIUS);
        sphereMesh.setTextureMode(Sphere.TextureMode.Projected);
        Geometry moon = new Geometry("Moon", sphereMesh);

        moonMat = new Material(assetManager, "MatDefs/Moon/Moon.j3md");
        moonMat.setColor("HighlandColor", new ColorRGBA(0.75f, 0.73f, 0.70f, 1f));
        moonMat.setColor("MareColor", new ColorRGBA(0.30f, 0.29f, 0.29f, 1f));
        moonMat.setColor("AmbientColor", new ColorRGBA(0.02f, 0.02f, 0.03f, 1f));
        moonMat.setColor("LightColor", ColorRGBA.White);
        moonMat.setFloat("Roughness", 0.95f);
        moonMat.setFloat("CraterScale", 6f);
        moonMat.setFloat("CraterStrength", 1f);
        moonMat.setFloat("TerrainScale", 1.5f);
        moonMat.setFloat("SurgeStrength", 0.6f);
        moonMat.setFloat("SpecularStrength", 0f); // regolith isn't glossy; a highlight looks plasticky
        moonMat.setInt("Octaves", 4);

        // Real lunar albedo map (equirectangular). Drives surface color; the
        // procedural crater/terrain path is bypassed in the shader when this is on.
        moonMat.setTexture("AlbedoMap", assetManager.loadTexture("Textures/2k_moon.jpg"));
        moonMat.setBoolean("UseAlbedoMap", true);

        // Directional "sun". The Moon shader reads its light from material params,
        // so we mirror the light into the material via syncMoonLight().
        sun = new DirectionalLight();
        sun.setDirection(SUN_DIRECTION.normalize());
        sun.setColor(ColorRGBA.White);
        syncMoonLight();

        moon.setMaterial(moonMat);
        moon.setLocalTranslation(MOON_POSITION);
        moonNode.attachChild(moon);
    }

    private void syncMoonLight() {
        moonMat.setVector3("LightDirection", sun.getDirection());
        moonMat.setColor("LightColor", sun.getColor());
    }

    @Override
    protected void onEnable() {
        rootNode.attachChild(moonNode);
        rootNode.addLight(sun);
    }

    @Override
    protected void onDisable() {
        moonNode.removeFromParent();
        rootNode.removeLight(sun);
    }

    @Override
    protected void cleanup(Application app) {
        moonNode.removeFromParent();
        rootNode.removeLight(sun);
    }
}

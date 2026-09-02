package dev.jamal.ecosystem.ecosystemsimulation.game.demo;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Sphere;

/**
 * Isolated test: a procedurally-shaded man-made satellite lit by a directional
 * "sun". Sibling of {@link MoonDemo} — built from primitives (gold-foil bus,
 * two photovoltaic wings, a dish) so a single custom shader can drive the whole
 * look. The Satellite.j3md material does double duty: hull parts render the
 * metallic MLI path, and the wings flip the {@code IsSolarPanel} boolean to hit
 * the procedural solar-cell path (a {@code SOLAR_PANEL} shader define).
 *
 * Drop-in:  stateManager.attach(new SatelliteDemo());
 * Rip-out:  delete that line and this file. Touches nothing else.
 *
 * Assets expected: MatDefs/Satellite/Satellite.j3md,
 *                  Shaders/Satellite/Satellite.{vert,frag}
 *
 * Note on Vulkan: jMonkeyEngine 3.x renders through OpenGL (LWJGL3); these GLSL
 * shaders are executed by the OpenGL driver. There is no Vulkan backend to
 * switch this onto — this demo exercises the shader pipeline, not the API.
 */
public class SatelliteDemo extends BaseAppState {

    // Earth sits at the origin (radius 6371). Park the satellite off to one
    // side and scale it well past life-size so it actually reads at this range.
    private static final Vector3f SATELLITE_POSITION = new Vector3f(-9000f, 4000f, 6000f);
    private static final Vector3f SUN_DIRECTION = new Vector3f(-0.5f, -0.4f, -0.6f);
    private static final float SPIN_SPEED = 0.15f; // radians/sec, gentle tumble

    private AssetManager assetManager;
    private Node rootNode;
    private Node satelliteNode; // single wrapper -> one attach/detach
    private Material hullMat;
    private Material panelMat;
    private DirectionalLight sun;
    private float spin;

    @Override
    protected void initialize(Application app) {
        this.assetManager = app.getAssetManager();
        this.rootNode = ((SimpleApplication) app).getRootNode();

        satelliteNode = new Node("SatelliteDemoNode");

        // Directional "sun". The Satellite shader reads its light from material
        // params, so we mirror the light into both materials via syncLight().
        sun = new DirectionalLight();
        sun.setDirection(SUN_DIRECTION.normalize());
        sun.setColor(ColorRGBA.White);

        hullMat = new Material(assetManager, "MatDefs/Satellite/Satellite.j3md");
        hullMat.setColor("BaseColor", new ColorRGBA(0.85f, 0.68f, 0.22f, 1f)); // gold MLI foil
        hullMat.setColor("AmbientColor", new ColorRGBA(0.03f, 0.03f, 0.04f, 1f));
        hullMat.setFloat("Metalness", 0.9f);
        hullMat.setFloat("Roughness", 0.45f);
        hullMat.setFloat("SpecularStrength", 1.0f);
        hullMat.setFloat("RimStrength", 0.25f);
        hullMat.setFloat("FoilStrength", 0.6f);
        hullMat.setBoolean("IsSolarPanel", false);

        panelMat = new Material(assetManager, "MatDefs/Satellite/Satellite.j3md");
        panelMat.setColor("AmbientColor", new ColorRGBA(0.02f, 0.02f, 0.04f, 1f));
        panelMat.setColor("PanelColor", new ColorRGBA(0.05f, 0.09f, 0.28f, 1f));
        panelMat.setColor("PanelLineColor", new ColorRGBA(0.55f, 0.58f, 0.62f, 1f));
        panelMat.setFloat("PanelCellScale", 10f);
        panelMat.setFloat("Metalness", 0.1f);
        panelMat.setFloat("Roughness", 0.35f);
        panelMat.setFloat("SpecularStrength", 1.4f);
        panelMat.setFloat("RimStrength", 0.15f);
        panelMat.setBoolean("IsSolarPanel", true);

        syncLight();

        // Central bus (gold-foil box).
        Geometry bus = new Geometry("SatBus", new Box(500f, 420f, 420f));
        bus.setMaterial(hullMat);
        satelliteNode.attachChild(bus);

        // Two solar-panel wings + the arms that hold them out from the bus.
        satelliteNode.attachChild(wing(-2500f));
        satelliteNode.attachChild(wing(2500f));
        satelliteNode.attachChild(arm(-750f));
        satelliteNode.attachChild(arm(750f));

        // A dish antenna on top: a squashed sphere on a short mast.
        Geometry mast = new Geometry("SatMast", new Box(50f, 130f, 50f));
        mast.setMaterial(hullMat);
        mast.setLocalTranslation(0f, 550f, 0f);
        satelliteNode.attachChild(mast);

        Geometry dish = new Geometry("SatDish", new Sphere(24, 24, 320f));
        dish.setMaterial(hullMat);
        dish.setLocalScale(1f, 0.28f, 1f);
        dish.setLocalTranslation(0f, 720f, 0f);
        satelliteNode.attachChild(dish);

        satelliteNode.setLocalTranslation(SATELLITE_POSITION);
    }

    /** One photovoltaic wing (thin box) offset along X by {@code x}. */
    private Geometry wing(float x) {
        Geometry g = new Geometry("SatPanel", new Box(1500f, 850f, 25f));
        g.setMaterial(panelMat);
        g.setLocalTranslation(x, 0f, 0f);
        return g;
    }

    /** Thin structural arm linking the bus edge to a wing at offset {@code x}. */
    private Geometry arm(float x) {
        Geometry g = new Geometry("SatArm", new Box(250f, 55f, 55f));
        g.setMaterial(hullMat);
        g.setLocalTranslation(x, 0f, 0f);
        return g;
    }

    private void syncLight() {
        Vector3f dir = sun.getDirection();
        hullMat.setVector3("LightDirection", dir);
        hullMat.setColor("LightColor", sun.getColor());
        panelMat.setVector3("LightDirection", dir);
        panelMat.setColor("LightColor", sun.getColor());
    }

    @Override
    public void update(float tpf) {
        // Gentle tumble so the specular sheen sweeps across the foil and glass.
        spin += tpf * SPIN_SPEED;
        satelliteNode.setLocalRotation(new Quaternion().fromAngles(0.2f, spin, 0f));
    }

    @Override
    protected void onEnable() {
        rootNode.attachChild(satelliteNode);
        rootNode.addLight(sun);
    }

    @Override
    protected void onDisable() {
        satelliteNode.removeFromParent();
        rootNode.removeLight(sun);
    }

    @Override
    protected void cleanup(Application app) {
        satelliteNode.removeFromParent();
        rootNode.removeLight(sun);
    }
}

package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Sphere;
import com.jme3.util.TangentBinormalGenerator;
import com.jme3.util.mikktspace.MikktspaceTangentGenerator;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.Earth;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.GeoCoordinate;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.User;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.utils.Marker;
import dev.jamal.ecosystem.ecosystemsimulation.game.services.MarkerService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EarthRender extends BaseAppState {
    private static AssetManager assetManager;
    private Node rootNode;
    private static Node earthNode;
    private Geometry earth;
    private Geometry clouds;
    private User user;
    private static MarkerService ms;

    private static final float SPIN_SPEED = 0.1f;
    private static final float LON_OFFSET = 0f;
    private static final float LON_DIR = 1f;
    private static final float LAT_DIR = 1f;

    public EarthRender(User user, MarkerService ms) {
        this.user = user;
        this.ms = ms;
    }

    public Geometry getEarth() {
        return earth;
    }

    public Geometry getClouds() {
        return clouds;
    }

    public Node getEarthNode() {
        return earthNode;
    }

    public static Vector3f latLonToVector3f(float lat, float lon, float radius) {
        float latRad = FastMath.DEG_TO_RAD * (LAT_DIR * lat);
        float lonRad = FastMath.DEG_TO_RAD * (LON_DIR * lon +
                LON_OFFSET);
        float rp = radius * FastMath.cos(latRad);   //
        float x  = rp * FastMath.cos(lonRad);
        float y  = rp * FastMath.sin(lonRad);
        float z  = radius * FastMath.sin(latRad);   // +Z =
        return new Vector3f(x, y, z);
    }


    public static void placeMarker(float lat, float lon) {
        GeoCoordinate gc = new GeoCoordinate(lat, lon, 6400f);
        ms.createMarker(gc);
        renderMarker(gc);
    }

    private static void renderMarker(GeoCoordinate gc){
        for (Map.Entry<Long, Marker> m : ms.getM().entrySet()){
            if (!m.getValue().getHasBeenRendered()) {
                MarkerView mk = new MarkerView(assetManager, gc);
                earthNode.attachChild(mk.getMarker());
                m.getValue().setHasBeenRendered(true);

            }
        }
    }



    @Override
    protected void initialize(Application app) {
        this.assetManager = app.getAssetManager();
        this.rootNode = ((SimpleApplication) app).getRootNode();


        earthNode = new Node("EarthNode");
        Sphere sphereMesh = new Sphere(64, 64, 6371f);
        sphereMesh.setTextureMode(Sphere.TextureMode.Projected);
        // Lighting.j3md's NormalMap path needs a per-vertex tangent basis, which
        // Sphere doesn't create. Without this the normal map yields degenerate
        // normals and the lit surface renders flat gray under a directional light.
//        TangentBinormalGenerator.generate(sphereMesh);
        MikktspaceTangentGenerator.generate(sphereMesh);
        earth = new Geometry("Earth", sphereMesh);
        Material mat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");

        mat.setTexture("DiffuseMap", assetManager.loadTexture("Textures/2k_earth_daymap.jpg"));
        mat.setTexture("NormalMap", assetManager.loadTexture("Textures/2k_earth_normal_map.jpg"));
        mat.setTexture("SpecularMap", assetManager.loadTexture("Textures/earth_specular.jpg"));

        mat.setFloat("Shininess", 32f); // range 1–128, higher = tighter highlight
        mat.setBoolean("UseMaterialColors", true);
        mat.setColor("Specular", ColorRGBA.White);
        mat.setColor("Diffuse", ColorRGBA.White);
        mat.setColor("Ambient", new ColorRGBA(0.1f, 0.1f, 0.1f, 1f));
        earth.setMaterial(mat);
        earthNode.attachChild(earth);

        // Clouds
        Sphere cloudMesh = new Sphere(64, 64, 6431f);
        cloudMesh.setTextureMode(Sphere.TextureMode.Projected);
        clouds = new Geometry("Clouds", cloudMesh);
        Material cloudMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        cloudMat.setTexture("ColorMap", assetManager.loadTexture("Textures/earth_clouds.jpg"));
        cloudMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Additive);
        cloudMat.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
        clouds.setQueueBucket(com.jme3.renderer.queue.RenderQueue.Bucket.Transparent);
        clouds.setMaterial(cloudMat);
        earthNode.attachChild(clouds);
        earthNode.rotate(-FastMath.HALF_PI, FastMath.PI, 0);
    }

    @Override
    public void update(float tpf) {
        earthNode.rotate(0, 0, SPIN_SPEED * tpf);



    }


    @Override
    protected void cleanup(Application app) {
        earthNode.removeFromParent();

    }

    @Override
    protected void onEnable() {
        rootNode.attachChild(earthNode);

    }

    @Override
    protected void onDisable() {
        earthNode.removeFromParent();

    }
}

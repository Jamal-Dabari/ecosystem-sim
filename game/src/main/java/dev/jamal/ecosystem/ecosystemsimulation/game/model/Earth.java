package dev.jamal.ecosystem.ecosystemsimulation.game.model;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Sphere;

public class Earth {

    private AssetManager assetManager;
    private Geometry earth;
    private Geometry clouds;

    public Earth(AssetManager assetManager, Node rootNode) {
        this.assetManager = assetManager;

        Sphere sphereMesh = new Sphere(64, 64, 6371f);
        sphereMesh.setTextureMode(Sphere.TextureMode.Projected);
        earth = new Geometry("Earth", sphereMesh);
        Material mat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        // mat.setTexture("DiffuseMap",
        // assetManager.loadTexture("Textures/earth_diffuse.jpg"));
        mat.setTexture("DiffuseMap", assetManager.loadTexture("Textures/2k_earth_daymap.jpg"));
        mat.setTexture("NormalMap", assetManager.loadTexture("Textures/2k_earth_normal_map.jpg"));
        mat.setTexture("SpecularMap", assetManager.loadTexture("Textures/earth_specular.jpg"));

        mat.setFloat("Shininess", 32f); // range 1–128, higher = tighter highlight
        mat.setBoolean("UseMaterialColors", true);
        mat.setColor("Specular", ColorRGBA.White);
        mat.setColor("Diffuse", ColorRGBA.White);
        mat.setColor("Ambient", new ColorRGBA(0.1f, 0.1f, 0.1f, 1f));
        earth.setMaterial(mat);
        earth.rotate(-FastMath.HALF_PI, FastMath.PI, 0);
        rootNode.attachChild(earth);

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
        clouds.rotate(-FastMath.HALF_PI, FastMath.PI, 0);
        rootNode.attachChild(clouds);

    }

    public Geometry getEarth() {
        return earth;
    }

    public Geometry getClouds() {
        return clouds;
    }

    public static Vector3f latLonToVector3f(float lat, float lon, float radius) {
        float latRad = FastMath.DEG_TO_RAD * lat;
        float lonRad = FastMath.DEG_TO_RAD * lon;

        float x = radius * FastMath.cos(latRad) * FastMath.cos(lonRad);
        float y = radius * FastMath.sin(latRad);
        float z = radius * FastMath.cos(latRad) * FastMath.sin(lonRad);

        return new Vector3f(x, y, z);
    }

    public Geometry placeMarker(float lat, float lon, Node rootNode) {
        Vector3f position = latLonToVector3f(lat, lon, 6500f);

        // Apply same rotation as Earth to align coordinates with texture
        // com.jme3.math.Quaternion earthRot = new com.jme3.math.Quaternion();
        Quaternion earthRotation = new Quaternion();
        earthRotation.fromAngles(-FastMath.HALF_PI, FastMath.PI, 0);
        position = earthRotation.mult(position);

        Sphere markerMesh = new Sphere(8, 8, 2000f);
        Geometry marker = new Geometry("Marker", markerMesh);

        Material mat = new Material(assetManager,
                "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", ColorRGBA.Red);

        marker.setMaterial(mat);
        marker.setLocalTranslation(position);
        rootNode.attachChild(marker);
        return marker;
    }
}

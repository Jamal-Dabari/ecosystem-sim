package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.Sphere;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.GeoCoordinate;

public class MarkerView {
    private final Geometry marker;
    private final Material mat;

    public MarkerView (AssetManager am, GeoCoordinate gc){
        Vector3f position = EarthRender.latLonToVector3f(gc.latitude, gc.longitude, gc.radius);
        Sphere markerMesh = new Sphere(8, 8 , 800f);
        marker = new Geometry("Marker", markerMesh);
        mat = new Material(am, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", ColorRGBA.Red);
        marker.setMaterial(mat);
        marker.setLocalTranslation(position);
    }

    public Geometry getMarker() {return marker;}


}

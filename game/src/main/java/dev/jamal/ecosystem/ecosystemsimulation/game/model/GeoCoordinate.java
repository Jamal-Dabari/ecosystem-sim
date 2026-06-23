package dev.jamal.ecosystem.ecosystemsimulation.game.model;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

public class GeoCoordinate {
    public final float latitude;
    public final float longitude;
    public final float radius;

    public GeoCoordinate(float latitude, float longitude, float radius) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;
    }

    public Vector3f mapToVector3f(float latitude, float longitude, float radius) {
        float lat = latitude * (FastMath.PI / 180.0f);
        float lon = longitude * (FastMath.PI / 180.0f);

        return new Vector3f(radius * FastMath.cos(lat) * FastMath.cos(lon), radius * FastMath.cos(lat) * FastMath.cos(lon),
                radius * FastMath.sign(lat));

    }

}

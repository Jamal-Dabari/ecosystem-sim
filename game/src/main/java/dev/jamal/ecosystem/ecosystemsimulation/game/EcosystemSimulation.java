package dev.jamal.ecosystem.ecosystemsimulation.game;

import com.jme3.app.SimpleApplication;
import com.jme3.app.state.AppState;
import com.jme3.light.AmbientLight;
import com.jme3.math.ColorRGBA;
import dev.jamal.ecosystem.ecosystemsimulation.game.data.EoApiClient;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.Earth;

import java.io.IOException;

//import com.jme3.math.Vector3f;
//import com.jme3.light.DirectionalLight;

/**
 * The JMonkeyEngine game entry, you should only do initializations for your
 * game here, game logic is handled by
 * Custom states {@link com.jme3.app.state.BaseAppState}, Custom controls
 * {@link com.jme3.scene.control.AbstractControl}
 * and your custom entities implementations of the previous.
 *
 */
public class EcosystemSimulation extends SimpleApplication {
    private Earth earth;
    private EoApiClient test;

    public EcosystemSimulation() {
    }

    public EcosystemSimulation(AppState... initialStates) {
        super(initialStates);
    }

    @Override
    public void simpleInitApp() {
        earth = new Earth(assetManager, rootNode);

        cam.setLocation(new com.jme3.math.Vector3f(0, 2100f, 20000f));
        cam.lookAt(com.jme3.math.Vector3f.ZERO, com.jme3.math.Vector3f.UNIT_Y);
        cam.setFrustumFar(100000f);

        AmbientLight ambient = new AmbientLight();
        ambient.setColor(ColorRGBA.White.mult(1.0f));
        rootNode.addLight(ambient);

        try {
            while (true) {
                test = new EoApiClient();
                System.out.println("look here!!!!!!:  " + test);
            }
        } catch (InterruptedException | IOException e) {
            e.printStackTrace();
        }

    }

    @Override
    public void simpleUpdate(float tpf) {
        earth.getEarth().rotate(0, 0, 0 - 000.1f * tpf);
        earth.getClouds().rotate(0, 0, -.1f * tpf);
        earth.placeMarker(11140.7f, -11174.0f, rootNode);
    }

}

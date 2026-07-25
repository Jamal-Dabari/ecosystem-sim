package dev.jamal.ecosystem.ecosystemsimulation.game;

import com.jme3.app.SimpleApplication;
import com.jme3.app.state.AppState;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.BloomFilter;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.Earth;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.User;
import dev.jamal.ecosystem.ecosystemsimulation.game.services.EoApiService;
import dev.jamal.ecosystem.ecosystemsimulation.game.services.MarkerService;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.EarthRender;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.InputMenu;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.TestNewUserMenu;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.UserMenuState;

import java.io.IOException;
import java.util.Arrays;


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
    private EarthRender earthRender;
    private EoApiService eo;
    private UserMenuState us;
    private User user;

    public EcosystemSimulation(){}
    public EcosystemSimulation(AppState... initialStates) {
        super(initialStates);
    }

    @Override
    public void simpleInitApp() {
        cam.setLocation(new com.jme3.math.Vector3f(0, 2100f, 20000f));
        cam.setViewPort(0, 1, 0,1);
        cam.lookAt(com.jme3.math.Vector3f.ZERO, com.jme3.math.Vector3f.UNIT_Y);
        cam.setFrustumFar(1000000f);
        flyCam.setDragToRotate(true);
        flyCam.setMoveSpeed(2000f);

        AmbientLight ambient = new AmbientLight();
        ambient.setColor(ColorRGBA.White.mult(0.04f));
        rootNode.addLight(ambient);

        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-.5f, -.4f, -.6f).normalizeLocal());
        sun.setColor(ColorRGBA.White.mult(1.2f));
        rootNode.addLight(sun);

        FilterPostProcessor fpp = new FilterPostProcessor(assetManager);
        fpp.setNumSamples(4);
        BloomFilter bloom = new BloomFilter(BloomFilter.GlowMode.Scene);
        bloom.setBloomIntensity(1.4f);
        fpp.addFilter(bloom);
        viewPort.addProcessor(fpp);



       // Reference menu (Lemur). Attaching the AppState is all it takes to show it.
       // See MainMenuState for a heavily-commented walkthrough of how it works.
       // stateManager.attach(new MainMenuState());
        user = new User("Jamal", "2212", Arrays.asList(12.1f, 21.1f));
        MarkerService ms = new MarkerService();
        us = new UserMenuState(user, ms);
        TestNewUserMenu tus = new TestNewUserMenu();
        EarthRender render = new EarthRender(user, ms);
        stateManager.attach(render);
//        stateManager.attach(us);
        stateManager.attach(tus);
        stateManager.attach(new dev.jamal.ecosystem.ecosystemsimulation.game.demo.MoonDemo()); // demo: remove this line + MoonDemo.java to rip out
        stateManager.attach(new dev.jamal.ecosystem.ecosystemsimulation.game.demo.SatelliteDemo()); // demo: remove this line + SatelliteDemo.java to rip out
       // stateManager.attach(new dev.jamal.ecosystem.ecosystemsimulation.game.demo.FirstPersonWorldDemo()); // demo: press F to enter a first-person open world; remove this line + FirstPersonWorldDemo.java to rip out
        stateManager.attach(new dev.jamal.ecosystem.ecosystemsimulation.game.ui.Views.NewsView()); // demo: press F to enter a first-person open world; remove this line + FirstPersonWorldDemo.java to rip out

        new Thread( () ->   {
            try {
                eo = new EoApiService();
            } catch (IOException | InterruptedException e) {
                throw new RuntimeException(e);
            }
            //   eo.decodeEvents();
            //   eo.decodeCategories();
        }).start();

    }


}

package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.simsilica.lemur.Container;

public class TestNewUserMenu extends InputMenu {

    public TestNewUserMenu() { super("Welcome User");}

    @Override
    protected void buildContent(Container menu, Application app) {
        AppStateManager stateManager = app.getStateManager();
        LatLonMenu lat = new LatLonMenu();
        addButton("Place Marker", source -> {
            //EarthRender.placeMarker((float) Math.random() * 180 -90, (float) Math.random() * 360 -180);
            stateManager.attach(lat);
        });
    }
}

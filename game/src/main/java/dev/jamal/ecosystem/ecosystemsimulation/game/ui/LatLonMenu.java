package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.jme3.math.ColorRGBA;
import com.simsilica.lemur.Container;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.Earth;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.utils.PlaceHolderText;

import java.util.ArrayList;
import java.util.List;

public class LatLonMenu extends InputMenu {

    public LatLonMenu() {super("Enter Lat & long");}

    @Override
    protected void buildContent(Container menu, Application app) {

        PlaceHolderText latField = addPlaceHolderText("Enter Latitude");
        PlaceHolderText lonField = addPlaceHolderText("Enter Longitude");

        addButton("Submit", source -> {
            List<Float> coords = parseInput(latField, lonField);

            if (coords != null) {
                float lat = coords.get(0);
                float lon = coords.get(1);
                EarthRender.placeMarker(lat, lon);
                getStateManager().detach(this);

            }

        });



        adjustPosition((float) app.getCamera().getHeight() /2, (float) app.getCamera().getWidth() /2);
    }

    private List<Float> parseInput(PlaceHolderText latPlace, PlaceHolderText lonPlace) {

        try {
            List<Float> list = new ArrayList<>();
            list.add(Float.parseFloat(latPlace.getValue()));
            list.add(Float.parseFloat(lonPlace.getValue()));
            return list;
        } catch (NumberFormatException  | IndexOutOfBoundsException e) {
            addWarningBanner("There was an error parsing the lat/long");
            getStateManager().detach(this);
            return null;
        }

    }
}

package dev.jamal.ecosystem.ecosystemsimulation.game.services;

import dev.jamal.ecosystem.ecosystemsimulation.game.model.GeoCoordinate;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.utils.Marker;

import java.util.HashMap;
import java.util.Map;


public class MarkerService {
    private static final Map<Long, Marker> m = new HashMap<>();
    private long id;

    public void createMarker(GeoCoordinate gc){
        Marker marker = new Marker(++id, gc);
        m.put(marker.getId(), marker);
    }

    public void deleteMarker(long id){
        m.remove(id);
    }

    public void deactivate(long id){
        Marker mk = m.get(id);
        if (mk != null) mk.deactivate();
    }

    public Map<Long, Marker> getM(){
        return m;
    }


}

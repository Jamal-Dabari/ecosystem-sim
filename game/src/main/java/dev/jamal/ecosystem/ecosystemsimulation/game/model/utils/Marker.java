package dev.jamal.ecosystem.ecosystemsimulation.game.model.utils;

import dev.jamal.ecosystem.ecosystemsimulation.game.data.EoEvent;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.GeoCoordinate;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.User;

public class Marker {
    private final long id;
    private final GeoCoordinate coordinate;
    private User user;
    private boolean isActive;
    private String label;
    private EoEvent event;
    private boolean isClicked;
    private boolean hasBeenRendered;



   public Marker(long id, GeoCoordinate coordinate){
       this.id = id;
       this.coordinate = coordinate;
       this.isActive = true;
       this.hasBeenRendered = false;
   }

    public long getId() {
        return id;
    }
    public boolean isActive() {
        return isActive;
    }
    public void deactivate(){this.isActive = false;}
    public GeoCoordinate getCoordinate(){return coordinate;}
    public boolean getIsClicked(){return isClicked;}
    public void setClicked(boolean clicked) {isClicked = clicked;}
    public boolean getHasBeenRendered(){return hasBeenRendered;}
    public void setHasBeenRendered(boolean hasBeenRendered) {this.hasBeenRendered = hasBeenRendered;}

    @Override
    public String toString() {
        return "Marker at Lat: " + coordinate.latitude + ", Long: " + coordinate.longitude;
    }
}

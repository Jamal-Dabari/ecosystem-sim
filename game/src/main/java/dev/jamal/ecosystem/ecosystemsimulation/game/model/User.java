package dev.jamal.ecosystem.ecosystemsimulation.game.model;

//import dev.jamal.ecosystem.ecosystemsimulation.game.ui.Marker;

import java.util.ArrayList;
import java.util.List;

public class User {
    private String name;
    private String address;
    private List<Float> location;
 //   private List<Marker> markers;

    public User (String name, String address, List<Float> location) {
        this.name = name;
        this.address = address;
        this.location = location;
   //     this.markers = new ArrayList<>();

    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public List<Float> getLocation() {
        return location;
    }

    public void setLocation(List<Float> location) {
        this.location = location;
    }

    /*
    public List<Marker> getMarkers() {
        return markers;
    }

    public void setMarkers(List<Marker> markers) {
        this.markers = markers;
    }

     */
}

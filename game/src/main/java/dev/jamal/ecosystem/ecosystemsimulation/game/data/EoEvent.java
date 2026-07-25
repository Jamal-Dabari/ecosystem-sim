package dev.jamal.ecosystem.ecosystemsimulation.game.data;


import java.util.List;

public class EoEvent {
    private String id;
    private String title;
    private String link;
    private List<EoSource> sources;
    private List<EoCategory> categoryList;
    private List<EoGeometry> geometryList;


    public String getTitle() {
        return title;
    }

    public String getId(){
       return id;
    }
}
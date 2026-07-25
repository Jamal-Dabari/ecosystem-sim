package dev.jamal.ecosystem.ecosystemsimulation.game.data;

import java.util.List;

public class EoResponse {
    private String title;
    private String description;
    private List<EoEvent> events;
    private List<EoCategory> categories;

    public List<EoEvent> getEvents() {
        return events;
    }

    public List<EoCategory> getCategories() {
        return categories;
    }
}

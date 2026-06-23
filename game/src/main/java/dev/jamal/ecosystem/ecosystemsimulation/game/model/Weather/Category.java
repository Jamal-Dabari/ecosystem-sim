package dev.jamal.ecosystem.ecosystemsimulation.game.model.Weather;

public enum Category {
    WILDFIRE(""),
    SEVERESTORE(""),
    VOLCANOES(""),
    SEALAKEICE(""),
    DROUGHT(""),
    DUSTHAZE(""),
    EARTHQUAKES(""),
    FLOODS(""),
    LANDSLIDES(""),
    MANMADE(""),
    SNOW(""),
    TEMPERATUREEXTREMES(""),
    WATERCOLOR("");

    private String title;

    private Category(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

}

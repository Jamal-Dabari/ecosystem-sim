package dev.jamal.ecosystem.ecosystemsimulation.game.model.Conteninents;

import dev.jamal.ecosystem.ecosystemsimulation.game.model.Biome;

public abstract class Continent {
    private final int landmass;
    private final int countries;
    // Billions
    private final double population;
    // private ArrayList<String> countryNames;
    private Biome[] biomes;

    protected Continent(int landmass, int countries, double population, Biome[] biomes) {
        this.landmass = landmass;
        this.countries = countries;
        this.population = population;
        this.biomes = biomes;
    }

    public int findLandmass() {
        return landmass;
    }

    public int findCountries() {
        return countries;
    }

    public double findPopulation() {
        return population;
    }

    public Biome[] listBiomes() {
        return biomes;
    }

}

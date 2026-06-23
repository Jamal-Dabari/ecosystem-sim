package dev.jamal.ecosystem.ecosystemsimulation.game.model;

public sealed interface Organism permits Plant, Herbivore, Carnivore, Omnivore {

    long id();

    double energy();

}

package dev.jamal.ecosystem.ecosystemsimulation.game.model;

public record Position(float x, float y, float z) {
    public static final Position SPAWN = new Position(0, 0, 0);

}

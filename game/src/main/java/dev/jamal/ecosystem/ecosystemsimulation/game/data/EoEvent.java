package dev.jamal.ecosystem.ecosystemsimulation.game.data;

public record EoEvent(String id, EoSource source, EoCategory category, EoStatus status, int limit, int days) {
}

package dev.jamal.ecosystem.ecosystemsimulation.game.data;

public record EoEvent(EoSource source, EoCategory category, EoStatus status, int limit, int days) {
}

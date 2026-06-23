package dev.jamal.ecosystem.ecosystemsimulation.game.model.Weather;

import java.time.LocalDateTime;
import java.util.Optional;

public record Geometry(Optional<Double> magnitudeValue, Optional<String> magnitudeUnit, LocalDateTime date,
                       GeoType type) {
}

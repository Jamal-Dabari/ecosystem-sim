package dev.jamal.ecosystem.ecosystemsimulation.game.data;

import java.util.List;

public interface Callback {
    void onEvents(List<EoEvent> events);
    void onError(Throwable t);
}

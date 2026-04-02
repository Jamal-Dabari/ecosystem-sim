
package dev.jamal.ecosystem.ecosystemsimulation.game.model;

public enum Biome {
  GRASSLAND(1, true),
  FOREST(.7f, true),
  DESERT(0, true),
  TUNDRA(0, true),
  WETLAND(.5f, true),
  MOUNTAIN(.25f, true),
  WATER(0, false),
  RIVER(0, false);

  private final boolean walkable;
  private final float fertility;

  private Biome(float fertility, boolean walkable) {
    this.fertility = fertility;
    this.walkable = walkable;
  }

  public boolean isWalkable() {
    return walkable;
  }
}

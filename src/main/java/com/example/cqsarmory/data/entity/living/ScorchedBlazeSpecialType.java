package com.example.cqsarmory.data.entity.living;

import java.util.function.Function;

public enum ScorchedBlazeSpecialType {
    FIRE_WALL(2, 4, 240, FireWallSpecial::new),
    FIRE_FOUNTAIN(1, 4, 240, FireFountainSpecial::new),
    FIRE_POOLS(1, 4, 200, FirePoolsSpecial::new),
    CHARGED_FIREBALL(1, 2, 200, ChargedFireballSpecial::new),
    BULLET_HELL(3, 4, 300, BulletHellSpecial::new);

    public final int minRods;
    public final int maxRods;
    public final int durationTicks;
    private final Function<ScorchedBlaze, ScorchedBlazeSpecial> factory;

    ScorchedBlazeSpecialType(int minRods, int maxRods, int durationTicks, Function<ScorchedBlaze, ScorchedBlazeSpecial> factory) {
        this.minRods = minRods;
        this.maxRods = maxRods;
        this.durationTicks = durationTicks;
        this.factory = factory;
    }

    public ScorchedBlazeSpecial create(ScorchedBlaze blaze) {
        return this.factory.apply(blaze);
    }
}
